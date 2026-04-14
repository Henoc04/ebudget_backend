package com.expertise.ebudget.payementorders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableFeignClients
@EnableJpaAuditing
@ComponentScan(basePackages = {
        "com.expertise.ebudget.payementorders",
        "com.expertise.ebudget.common.security"
})
public class PayementordersApplication {

	public static void main(String[] args) {
		SpringApplication.run(PayementordersApplication.class, args);
	}

}
