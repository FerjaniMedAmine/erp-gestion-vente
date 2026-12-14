package erp.sales.controller;

import erp.sales.model.ShopSettings;
import erp.sales.service.ShopSettingsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ShopSettingsController {
    private final ShopSettingsService settings;

    ShopSettingsController(ShopSettingsService settings) {
        this.settings = settings;
    }

    record SettingsInput(@NotBlank @Size(max = 80) String shopName, @NotNull Boolean orderingEnabled,
                         @NotNull Boolean quoteRequired) {}

    record SettingsView(String shopName, boolean orderingEnabled, boolean quoteRequired) {
        SettingsView(ShopSettings settings) {
            this(settings.getShopName(), settings.isOrderingEnabled(), settings.isQuoteRequired());
        }
    }

    @GetMapping("/shop")
    SettingsView current() {
        return new SettingsView(settings.current());
    }

    @PutMapping("/admin/settings")
    SettingsView update(@Valid @RequestBody SettingsInput input) {
        return new SettingsView(settings.update(input.shopName(), input.orderingEnabled(), input.quoteRequired()));
    }
}
