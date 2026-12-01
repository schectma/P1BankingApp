package com.p1g8.banking;

import com.p1g8.banking.config.DaoFactory;
import com.p1g8.banking.config.PropertiesLoader;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerProfileService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.ui.MainMenu;

import java.util.Properties;
import java.util.Scanner;

public class App {
    public static void main(String[] args) {
        try(Scanner scanner = new Scanner(System.in);
            DaoFactory daoFactory = new DaoFactory(PropertiesLoader.load())){

                CustomerRegistrationService registrationService = new CustomerRegistrationService(daoFactory.getCustomerDao());
            CustomerAuthenticationService authenticationService = new CustomerAuthenticationService(daoFactory.getCustomerDao());
            CustomerProfileService profileService = new CustomerProfileService(daoFactory.getCustomerDao());
                MainMenu mainMenu = new MainMenu(scanner, registrationService, authenticationService, profileService);

                mainMenu.show();
        } catch (RuntimeException e){
            System.out.println("Application error: " + e.getMessage());
        }
    }
}
