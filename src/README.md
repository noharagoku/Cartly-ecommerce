# E-Commerce Cart and Billing System

A beginner-friendly mini project using **HTML, CSS, JavaScript, and Java**.
## Author
- Daman

## Features
- Product catalogue served by the Java backend
- Add products to cart
- Increase/decrease quantity and remove items
- Customer name and billing
- Automatic subtotal, 5% GST, and grand total
- Printable invoice

## Requirements
- Java JDK 11 or newer
- A code editor (VS Code recommended)
- A web browser

No external Java libraries or database are required. Product data is stored in the Java source code and the cart is maintained in the browser.

## Run the project

1. Extract the ZIP file.
2. Open the project folder in VS Code or a terminal.
3. Check Java is installed:
   ```bash
   java -version
   javac -version
   ```
4. Compile the Java server:
   ```bash
   javac --add-modules jdk.httpserver -d out src/StoreServer.java
   ```
5. Start the server from the project root:
   ```bash
   java --add-modules jdk.httpserver -cp out StoreServer
   ```
6. Open this address in your browser:
   `http://localhost:8080`

Keep the terminal running while using the website. Press `Ctrl + C` to stop the server.

## How it works
- Java starts a small HTTP server on port 8080.
- The `/api/products` endpoint returns product information as JSON.
- JavaScript displays products and manages the cart in the browser.
- When the customer clicks **Generate Bill**, JavaScript sends cart items to `/api/bill`.
- Java validates the product IDs and quantities, calculates subtotal, GST (5%), and total, then returns the bill as JSON.
- The browser displays the invoice. Use **Print Invoice** to print or save it as PDF.

## Project structure
```text
ecommerce_cart_billing_project/
├── src/
│   └── StoreServer.java
├── public/
│   ├── index.html
│   ├── style.css
│   └── script.js
├── README.md
└── E_Commerce_Cart_Billing_14_Slide_Presentation.pptx
```

## Notes
- This is an educational demonstration, not a production payment system.
- It does not collect card details or process real payments.
- The cart is stored in browser memory and resets when the page is refreshed.
- GST is set to 5% for demonstration. Change `GST_RATE` in `StoreServer.java` if your assignment specifies another rate.
