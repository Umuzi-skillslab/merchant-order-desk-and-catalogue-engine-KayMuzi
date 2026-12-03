package helpers;

import domain.Order;
import domain.OrderItem;
import payment.PaymentMethod;

public class ReceiptFormatter {

    public static void printReceipt(Order order, PaymentMethod paymentMethod) {

        if (order == null || paymentMethod == null) {
            throw new IllegalArgumentException(
                    "Order and payment method are required to print a receipt."
            );
        }

        System.out.println("\n======================================");
        System.out.println("             PAYNEST RECEIPT");
        System.out.println("======================================");

        System.out.println("Order Number: " + order.getId());
        System.out.println("Customer: " + order.getCustomer().getName());
        System.out.println("Email: " + order.getCustomer().getEmail());

        System.out.println("--------------------------------------");
        System.out.println("ITEMS");

        for (OrderItem item : order.getItems()) {
            System.out.println(
                    item.getProduct().getName()
                            + " x " + item.getQuantity()
                            + " - R" + String.format("%.2f", item.calculateTotal())
            );
        }

        System.out.println("--------------------------------------");
        System.out.println(
                "TOTAL: R" + String.format("%.2f", order.calculateTotal())
        );

        System.out.println("Payment Method: " + paymentMethod.getPaymentType());
        System.out.println("Payment Status: SUCCESSFUL");

        System.out.println("======================================");
        System.out.println("       Thank you for shopping!");
        System.out.println("======================================");
    }
}