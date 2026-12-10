package fr.webnet.billetterie;

import org.springframework.boot.SpringApplication;

public class TestBilletterieApplication {

	public static void main(String[] args) {
		SpringApplication.from(BilletterieApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
