package erp.sales.service;

import erp.sales.model.ShopSettings;
import erp.sales.repository.ShopSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopSettingsService {
    private final ShopSettingsRepository settings;

    public ShopSettingsService(ShopSettingsRepository settings) {
        this.settings = settings;
    }

    public ShopSettings current() {
        return settings.findById(1).orElseGet(ShopSettings::new);
    }

    @Transactional
    public ShopSettings update(String shopName, boolean orderingEnabled, boolean quoteRequired) {
        var shop = current();
        shop.update(shopName, orderingEnabled, quoteRequired);
        return settings.save(shop);
    }
}
