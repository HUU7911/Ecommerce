package com.huumod.ecommerce;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication(scanBasePackages = "com.huumod")
@EntityScan(basePackages = {
        "com.huumod.identity.entity",
        "com.huumod.profile.entity",
        "com.huumod.product.entity",
        "com.huumod.cart.entity",
        "com.huumod.inventory.entity",
        "com.huumod.order.entity",
        "com.huumod.payment.entity"
})
@EnableJpaRepositories(basePackages = {
        "com.huumod.identity.repository",
        "com.huumod.profile.repository",
        "com.huumod.product.repository",
        "com.huumod.cart.repository",
        "com.huumod.inventory.repository",
        "com.huumod.order.repository",
        "com.huumod.payment.repository"
})
@EnableMongoRepositories(basePackages = "com.huumod.file.repository")
@EnableElasticsearchRepositories(basePackages = "com.huumod.search.repository")
@EnableFeignClients(basePackages = {
        "com.huumod.notification",
        "com.huumod.ecommerce"
})
public class EcommerceApplication {

    public static void main(String[] args) {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        dotenv.entries().forEach(entry ->
                System.setProperty(entry.getKey(), entry.getValue())
        );

        SpringApplication.run(EcommerceApplication.class, args);
    }
}