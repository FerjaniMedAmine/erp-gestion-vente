package erp.sales.controller;

import java.util.List;
import java.util.UUID;
import erp.sales.service.OrderService;
import erp.sales.service.OrderService.Item;
import erp.sales.service.OrderService.OrderView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api")
class OrderController {
    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    record OrderInput(@NotNull UUID checkoutId, @NotNull @Size(min = 1, max = 50)
                      List<@NotNull @Valid Item> items) {}

    @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED)
    OrderView place(Principal buyer, @Valid @RequestBody OrderInput input) {
        return orders.place(Long.parseLong(buyer.getName()), input.checkoutId(), input.items());
    }

    @GetMapping("/orders")
    List<OrderView> mine(Principal buyer) {
        return orders.forCustomer(Long.parseLong(buyer.getName()));
    }

    @GetMapping("/admin/orders")
    List<OrderView> all() {
        return orders.all();
    }

    @PutMapping("/admin/orders/{id}/confirm")
    OrderView confirm(@PathVariable long id) {
        return orders.confirm(id);
    }
}
