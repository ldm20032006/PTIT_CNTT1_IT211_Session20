package com.example.demo.jws_session20_bai3.config;

import com.example.demo.jws_session20_bai3.entity.AppUser;
import com.example.demo.jws_session20_bai3.entity.OrderItem;
import com.example.demo.jws_session20_bai3.entity.OrderStatus;
import com.example.demo.jws_session20_bai3.entity.Product;
import com.example.demo.jws_session20_bai3.entity.PurchaseOrder;
import com.example.demo.jws_session20_bai3.repository.AppUserRepository;
import com.example.demo.jws_session20_bai3.repository.ProductRepository;
import com.example.demo.jws_session20_bai3.repository.PurchaseOrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SampleDataConfig {

    @Bean
    public ApplicationRunner seedSampleData(
            AppUserRepository userRepository,
            ProductRepository productRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            PasswordEncoder passwordEncoder
    ) {
        return arguments -> {
            if (userRepository.existsByUsername("alice")) {
                return;
            }

            AppUser alice = userRepository.save(new AppUser(
                    "alice",
                    passwordEncoder.encode("password123"),
                    "alice@example.com"
            ));

            Product keyboard = productRepository.save(new Product("Mechanical Keyboard", new BigDecimal("129.99")));
            Product mouse = productRepository.save(new Product("Wireless Mouse", new BigDecimal("39.50")));
            Product monitor = productRepository.save(new Product("USB-C Monitor", new BigDecimal("229.00")));
            Product laptop = productRepository.save(new Product("Developer Laptop", new BigDecimal("1199.00")));

            PurchaseOrder completedOrder = new PurchaseOrder(
                    LocalDateTime.now().minusDays(7),
                    OrderStatus.COMPLETED,
                    alice
            );
            completedOrder.addItem(new OrderItem(completedOrder, keyboard, 1, keyboard.getPrice()));
            completedOrder.addItem(new OrderItem(completedOrder, mouse, 2, mouse.getPrice()));

            PurchaseOrder pendingOrder = new PurchaseOrder(
                    LocalDateTime.now().minusDays(2),
                    OrderStatus.PENDING,
                    alice
            );
            pendingOrder.addItem(new OrderItem(pendingOrder, laptop, 1, laptop.getPrice()));

            PurchaseOrder secondCompletedOrder = new PurchaseOrder(
                    LocalDateTime.now().minusDays(1),
                    OrderStatus.COMPLETED,
                    alice
            );
            secondCompletedOrder.addItem(new OrderItem(secondCompletedOrder, monitor, 1, monitor.getPrice()));
            secondCompletedOrder.addItem(new OrderItem(secondCompletedOrder, mouse, 1, mouse.getPrice()));

            purchaseOrderRepository.saveAll(List.of(completedOrder, pendingOrder, secondCompletedOrder));
        };
    }
}
