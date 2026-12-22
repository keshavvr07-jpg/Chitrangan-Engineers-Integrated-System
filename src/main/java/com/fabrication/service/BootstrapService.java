package com.fabrication.service;

import com.fabrication.dto.Requests;
import com.fabrication.entity.AppUser;
import com.fabrication.entity.Role;
import com.fabrication.entity.ServiceCategory;
import com.fabrication.entity.ServiceItem;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.ServiceCategoryRepository;
import com.fabrication.repository.ServiceItemRepository;
import com.fabrication.util.Slugs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Runs at start-up: creates the first admin (once), default company settings and the service catalogue.
 * The catalogue below comes from the company brief and the printed service card. The extra "200 ideas" list was not supplied,
 * so nothing is invented here: when it arrives it can be imported as inactive services.
 */
@Component
public class BootstrapService implements CommandLineRunner {
    private static final String[][] CATALOGUE = {
        {"Fabrication", "bi-hammer", "Metal and structural work for sheds, partitions and custom requirements.",
            "Industrial sheds & shed fabrication|Metal fabrication|Aluminium and glass partitions|Aluminium sliding windows|Custom fabrication|Structural fabrication|Industrial & domestic fabrication"},
        {"Interior Design & Decoration", "bi-lamp", "Planning and finishing for homes and offices, from kitchens to ceilings.",
            "Home interiors|Office interiors|Interior planning|Modular kitchens|Kitchen trolley|Wall decoration|False ceilings|POP work"},
        {"Real Estate", "bi-house-door", "Help with buying, selling, renting and managing property.",
            "Property buying and selling|Brokerage|Rental services|Property listings|Property management"},
        {"Redevelopment", "bi-buildings", "Renovation and redevelopment support for societies, flats, bungalows and older buildings.",
            "Society redevelopment|Old building renovation|Flat & bungalow renovation|Structural audit coordination|Redevelopment consultancy"},
        {"Painting & Decoration", "bi-brush", "Interior, exterior and decorative finishes.",
            "Interior painting|Exterior painting|Texture painting|Designer painting|Wood polishing|Wallpaper and murals"},
        {"Furniture & Woodwork", "bi-door-closed", "Made-to-measure furniture, carpentry and repairs.",
            "Custom furniture|Modular furniture|Office furniture|Carpentry|Furniture repair|Furniture manufacturing"},
        {"Civil Construction", "bi-bricks", "Residential and commercial construction, structural and finishing work.",
            "Residential construction|Commercial construction|RCC work|Brick work & plaster|Waterproofing|Flooring|Tiling|Civil repairs"},
        {"Technical & Utility", "bi-lightning-charge", "Electrical, plumbing, safety, solar and building-services work.",
            "Electrical work|Plumbing|CCTV|Fire safety & fire-fighting systems|Solar rooftop systems|Solar water heaters|HVAC & air conditioning|Home automation"},
        {"Architecture & Consultancy", "bi-rulers", "Drawings, estimates and consultancy to plan a project before it starts.",
            "Architectural planning|2D drawings|3D elevations|RCC design|Estimation|BOQ preparation|Project consultancy"},
        {"Property Management", "bi-key", "Maintenance, rentals and paperwork support for owners and societies.",
            "Property maintenance|Rental management|Documentation assistance|Property verification|Society maintenance"}
    };

    private final AppUserRepository users;
    private final ServiceCategoryRepository categories;
    private final ServiceItemRepository services;
    private final SettingsService settings;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;

    public BootstrapService(AppUserRepository users, ServiceCategoryRepository categories, ServiceItemRepository services, SettingsService settings,
                            PasswordEncoder encoder, @Value("${app.admin.email}") String adminEmail, @Value("${app.admin.password:}") String adminPassword) {
        this.users = users; this.categories = categories; this.services = services; this.settings = settings; this.encoder = encoder;
        this.adminEmail = adminEmail; this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        createAdminIfMissing();
        settings.seedDefaults();
        seedCatalogue();
    }

    private void createAdminIfMissing() {
        if (users.existsByRole(Role.ADMIN)) return;
        boolean generated = adminPassword == null || adminPassword.isBlank();
        String password = generated ? randomPassword() : adminPassword;
        if (!password.matches(Requests.PASSWORD_RULE))
            throw new IllegalStateException("ADMIN_PASSWORD must be 8-72 characters and include letters and numbers. Fix config/local.env and start again.");
        AppUser a = new AppUser();
        a.setFullName("Administrator");
        a.setEmail(adminEmail.trim().toLowerCase(Locale.ROOT));
        a.setPhone("0000000000");
        a.setPasswordHash(encoder.encode(password));
        a.setRole(Role.ADMIN);
        users.save(a);
        System.out.println();
        System.out.println("==================================================");
        System.out.println(" ADMIN CREATED");
        System.out.println(" Email   : " + a.getEmail());
        System.out.println(generated ? " Password: " + password + "   (shown once - copy it now)" : " Password: the ADMIN_PASSWORD you configured");
        System.out.println("==================================================");
        System.out.println();
    }

    private void seedCatalogue() {
        if (categories.count() > 0) return;
        int c = 0;
        for (String[] row : CATALOGUE) {
            ServiceCategory cat = new ServiceCategory();
            cat.setName(row[0]);
            cat.setSlug(Slugs.of(row[0]));
            cat.setIcon(row[1]);
            cat.setDescription(row[2]);
            cat.setSortOrder(++c);
            cat = categories.save(cat);
            int s = 0;
            for (String name : row[3].split("\\|")) {
                ServiceItem item = new ServiceItem();
                item.setCategory(cat);
                item.setName(name);
                String base = Slugs.of(name);
                String slug = base;
                int n = 2;
                while (services.existsBySlug(slug)) slug = base + "-" + n++;
                item.setSlug(slug);
                item.setSortOrder(++s);
                services.save(item);
            }
        }
    }

    private static String randomPassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        SecureRandom rnd = new SecureRandom();
        String p;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 14; i++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            p = sb.toString();
        } while (!p.matches(Requests.PASSWORD_RULE));
        return p;
    }
}
