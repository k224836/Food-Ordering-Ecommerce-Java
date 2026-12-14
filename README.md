# GUI-Based Food Ordering & E-Commerce Application (Java Swing)

A desktop food-ordering application developed in Java Swing. It demonstrates GUI design, event-driven programming, object-oriented programming, local file handling, account registration and login, order calculations, wallet payments, checkout validation, and invoice generation.

## Features

- User registration and login with locally stored account data.
- Passwords stored as salted PBKDF2 hashes rather than plain text.
- Food menu with quantity controls and automatic subtotal, tax, and total calculations.
- Demo wallet with locally persisted balance.
- Checkout options for wallet, cash, and a simulated card-payment selection.
- Customer address and phone-number validation.
- Text invoice generation for completed orders.

## Requirements

- JDK 11 or later.
- No external libraries are required.

## Run from the command line

Open a terminal in the project root and run:

```bash
javac -d out src/main/java/com/university/foodordering/Main.java
java -cp out com.university.foodordering.Main
```

You can also open the project folder in IntelliJ IDEA, Eclipse, or VS Code with the Java extensions, then run `Main.java`.

## Local data and privacy

When the application runs, it creates a local `data/` directory containing account data and generated invoices. This directory is intentionally excluded from Git by `.gitignore` because it can contain personal information. Each new clone starts with an empty local data directory.

The wallet top-up is a demonstration feature. Selecting Card does not connect to a bank or payment gateway and does not process a real payment.

## Project structure

```text
Food-Ordering-Ecommerce-Java/
├── src/
│   └── main/
│       └── java/
│           └── com/university/foodordering/
│               └── Main.java
├── .gitignore
└── README.md
```

## Academic note

This is a demonstration/academic application, not a production e-commerce or payment system. A real deployment would require a backend service, stronger account-management controls, secure payment-gateway integration, and appropriate privacy and security review.
