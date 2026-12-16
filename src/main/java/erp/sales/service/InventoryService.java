package erp.sales.service;

import erp.sales.model.*;
import erp.sales.repository.*;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class InventoryService {
    private final ProductRepository products;
    private final StockMovementRepository movements;

    public InventoryService(ProductRepository products, StockMovementRepository movements) {
        this.products = products;
        this.movements = movements;
    }

    public List<StockMovement> history(long id) {
        return movements.findTop100ByProduct_IdOrderByIdDesc(id);
    }

    public Product adjust(long id, int expected, int balance, String reason) {
        var product = products.findForUpdateById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Produit introuvable."));
        if (product.getStock() == null)
            throw new ResponseStatusException(BAD_REQUEST, "Un service n’a pas de stock.");
        if (product.getStock() != expected)
            throw new ResponseStatusException(CONFLICT, "Le stock a changé. Actualisez les stocks avant de réessayer.");
        if (balance != expected)
            movements.save(new StockMovement(product, balance, reason.strip(), null));
        return product;
    }

    // Lock in a consistent order even when carts list the same goods in different orders.
    public void allocate(SalesOrder order) {
        var ids = order.getLines().stream().map(OrderLine::getProductId).toList();
        var catalog = products.findByIdInOrderByIdAsc(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (var line : order.getLines()) {
            var product = catalog.get(line.getProductId());
            if (product == null) throw new ResponseStatusException(CONFLICT, "Article indisponible.");
            var available = product.getStock();
            if (available == null) continue;
            if (available < line.getQuantity())
                throw new ResponseStatusException(CONFLICT, "Stock insuffisant pour " + product.getName()
                        + " (" + available + " disponible(s)).");
            movements.save(new StockMovement(product, available - line.getQuantity(), "Commande", order.getId()));
        }
    }
}
