package erp.sales.service;

import erp.sales.model.*;
import erp.sales.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class QuotationService {
    private final QuotationRepository quotes;
    private final CustomerAccountRepository accounts;
    private final OrderService checkout;
    private final ShopSettingsService settings;

    public QuotationService(QuotationRepository quotes, CustomerAccountRepository accounts,
                            OrderService checkout, ShopSettingsService settings) {
        this.quotes = quotes;
        this.accounts = accounts;
        this.checkout = checkout;
        this.settings = settings;
    }

    public record Price(@Positive long productId, @Min(1) @Max(999) int quantity,
                        @NotNull @PositiveOrZero @Digits(integer=10, fraction=2) BigDecimal unitPrice) {}
    public record Offer(@NotNull @FutureOrPresent LocalDate validUntil,
                        @NotNull @PositiveOrZero @DecimalMax("100") @Digits(integer=3, fraction=2) BigDecimal discount,
                        @NotNull @Size(min=1, max=50) List<@NotNull @Valid Price> lines) {}

    public record View(long id, String customerName, String customerEmail, Quotation.Status status,
                       Instant createdAt, Instant sentAt, Instant decidedAt, LocalDate validUntil,
                       String currency, BigDecimal discount, List<OrderLine> requested, List<OrderLine> offered,
                       List<OrderLine> lines, BigDecimal total, Long orderId) {
        static View from(Quotation q) {
            var lines = q.netLines();
            return new View(q.getId(), q.getCustomerName(), q.getCustomerEmail(), q.status(),
                    q.getCreatedAt(), q.getSentAt(), q.getDecidedAt(), q.getValidUntil(),
                    q.getCurrency(), q.getDiscount(), q.getRequested(), q.getOffered(), lines,
                    lines.stream().map(OrderLine::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add), q.getOrderId());
        }
    }

    @Transactional(readOnly = true)
    public List<View> mine(long accountId) {
        return quotes.findByAccount_IdOrderByIdDesc(accountId).stream().map(View::from).toList();
    }

    @Transactional(readOnly = true)
    public List<View> all() {
        return quotes.findAllByOrderByIdDesc().stream().map(View::from).toList();
    }

    private void requireOpen() {
        if (!settings.current().isOrderingEnabled())
            throw new ResponseStatusException(CONFLICT, "Les commandes sont fermées.");
    }

    public View request(long accountId, UUID checkoutId, List<OrderService.Item> items) {
        var account = accounts.findForUpdateById(accountId)
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED));
        var existing = quotes.findByAccount_IdAndCheckoutId(accountId, checkoutId);
        if (existing.isPresent()) return View.from(existing.get());
        requireOpen();
        var cart = checkout.validateCart(items);
        return View.from(quotes.save(new Quotation(account, checkoutId, cart.currency(), cart.lines())));
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Devis introuvable.");
    }

    public View send(long id, Offer offer) {
        var quote = quotes.findForUpdateById(id).orElseThrow(QuotationService::missing);
        if (quote.status() != Quotation.Status.REQUESTED)
            throw new ResponseStatusException(CONFLICT, "Ce devis a déjà été envoyé.");
        var requested = quote.getRequested();
        var lines = new ArrayList<OrderLine>();
        for (var price : offer.lines()) {
            int index = lines.size();
            if (index >= requested.size() || requested.get(index).getProductId() != price.productId())
                throw new ResponseStatusException(BAD_REQUEST, "Les articles ne correspondent pas à la demande.");
            lines.add(new OrderLine(requested.get(index), price.unitPrice(), price.quantity()));
        }
        if (lines.size() != requested.size())
            throw new ResponseStatusException(BAD_REQUEST, "Devis incomplet.");
        quote.send(lines, offer.discount(), offer.validUntil());
        return View.from(quote);
    }

    public View decide(long accountId, long id, boolean accept) {
        var quote = quotes.findForUpdateByIdAndAccount_Id(id, accountId).orElseThrow(QuotationService::missing);
        var status = quote.status();
        if (status == (accept ? Quotation.Status.ACCEPTED : Quotation.Status.REJECTED)) return View.from(quote);
        if (status != Quotation.Status.SENT)
            throw new ResponseStatusException(CONFLICT, "Ce devis n’est plus disponible pour une réponse.");
        SalesOrder order = null;
        if (accept) {
            requireOpen();
            order = checkout.create(new SalesOrder(quote.getAccount(), UUID.randomUUID(), quote.getCurrency(), quote.netLines()));
        }
        quote.decide(order);
        return View.from(quote);
    }
}
