package erp.sales.controller;

import erp.sales.service.QuotationService;
import erp.sales.service.QuotationService.View;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class QuotationController {
    private final QuotationService quotes;

    QuotationController(QuotationService quotes) {
        this.quotes = quotes;
    }

    @PostMapping("/quotes") @ResponseStatus(HttpStatus.CREATED)
    View request(Principal buyer, @Valid @RequestBody OrderController.OrderInput input) {
        return quotes.request(Long.parseLong(buyer.getName()), input.checkoutId(), input.items());
    }

    @GetMapping("/quotes")
    List<View> mine(Principal buyer) {
        return quotes.mine(Long.parseLong(buyer.getName()));
    }

    @GetMapping("/admin/quotes")
    List<View> all() {
        return quotes.all();
    }

    @PutMapping("/admin/quotes/{id}/send")
    View send(@PathVariable long id, @Valid @RequestBody QuotationService.Offer offer) {
        return quotes.send(id, offer);
    }

    @PutMapping("/quotes/{id}/accept")
    View accept(Principal buyer, @PathVariable long id) {
        return quotes.decide(Long.parseLong(buyer.getName()), id, true);
    }

    @PutMapping("/quotes/{id}/reject")
    View reject(Principal buyer, @PathVariable long id) {
        return quotes.decide(Long.parseLong(buyer.getName()), id, false);
    }
}
