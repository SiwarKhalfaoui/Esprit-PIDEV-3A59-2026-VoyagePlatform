package tn.esprit.utils;

import com.stripe.Stripe;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

import java.awt.Desktop;
import java.io.InputStream;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class StripeService {

    // ── Config (loaded from config.properties — never hardcoded) ───────────
    private static final String SECRET_KEY;
    private static final String PUBLIC_KEY;
    private static final String SUCCESS_URL;
    private static final String CANCEL_URL;

    static {
        Properties props = new Properties();
        try (InputStream input = StripeService.class
                .getResourceAsStream("/config.properties")) {
            if (input != null) {
                props.load(input);
            } else {
                System.err.println("[Stripe] config.properties not found in resources!");
            }
        } catch (Exception e) {
            System.err.println("[Stripe] Failed to load config.properties: " + e.getMessage());
        }

        SECRET_KEY  = props.getProperty("STRIPE_SECRET_KEY", "");
        PUBLIC_KEY  = props.getProperty("STRIPE_PUBLIC_KEY", "");
        SUCCESS_URL = props.getProperty("STRIPE_SUCCESS_URL",
                "https://your-app.com/booking/success?session={CHECKOUT_SESSION_ID}");
        CANCEL_URL  = props.getProperty("STRIPE_CANCEL_URL",
                "https://your-app.com/booking/cancel");
    }

    // In-memory cache of last known session statuses (avoids redundant API calls)
    private static final Map<String, String> statusCache = new HashMap<>();

    // ── Public API ─────────────────────────────────────────────────────────

    /**
     * Creates a Stripe Checkout Session for the given amount and opens it in the browser.
     *
     * @param tourTitle  Product name shown on the Stripe page
     * @param amount     Total price in EUR
     * @param email      Pre-fill customer email
     * @return Stripe session ID, or null on error
     */
    public static String createCheckoutSession(String tourTitle, double amount, String email) {
        if (SECRET_KEY == null || SECRET_KEY.isEmpty()) {
            System.err.println("[Stripe] SECRET_KEY is missing. Check config.properties.");
            return null;
        }

        Stripe.apiKey = SECRET_KEY;

        try {
            long amountInCents = Math.round(amount * 100);

            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setCustomerEmail(email)
                    .setSuccessUrl(SUCCESS_URL)
                    .setCancelUrl(CANCEL_URL)
                    .addLineItem(SessionCreateParams.LineItem.builder()
                            .setQuantity(1L)
                            .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                    .setCurrency("eur")
                                    .setUnitAmount(amountInCents)
                                    .setProductData(SessionCreateParams.LineItem.PriceData
                                            .ProductData.builder()
                                            .setName(tourTitle)
                                            .build())
                                    .build())
                            .build())
                    .build();

            Session session    = Session.create(params);
            String  sessionId  = session.getId();
            String  checkoutUrl = session.getUrl();

            openBrowser(checkoutUrl);

            return sessionId;

        } catch (Exception e) {
            System.err.println("[Stripe] createCheckoutSession failed: " + e.getMessage());
            return null;
        }
    }

    /**
     * Polls Stripe to check if the session payment succeeded.
     * Returns true only when payment_status = "paid".
     */
    public static boolean isSessionPaid(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) return false;

        if ("paid".equals(statusCache.get(sessionId))) return true;

        Stripe.apiKey = SECRET_KEY;
        try {
            Session session = Session.retrieve(sessionId);
            String paymentStatus = session.getPaymentStatus();

            if ("paid".equals(paymentStatus)) {
                statusCache.put(sessionId, "paid");
                return true;
            }
        } catch (Exception e) {
            System.err.println("[Stripe] isSessionPaid error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Returns the Stripe PaymentIntent ID for a confirmed session.
     */
    public static String getPaymentIntentId(String sessionId) {
        if (sessionId == null) return null;
        Stripe.apiKey = SECRET_KEY;
        try {
            return Session.retrieve(sessionId).getPaymentIntent();
        } catch (Exception e) {
            System.err.println("[Stripe] getPaymentIntentId error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Returns the Stripe Checkout URL for a session (if you need to reopen it).
     */
    public static String getCheckoutUrl(String sessionId) {
        if (sessionId == null) return null;
        Stripe.apiKey = SECRET_KEY;
        try {
            return Session.retrieve(sessionId).getUrl();
        } catch (Exception e) {
            return null;
        }
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private static void openBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            } else {
                Runtime.getRuntime().exec(new String[]{"xdg-open", url});
            }
        } catch (Exception e) {
            System.err.println("[Stripe] Could not open browser: " + e.getMessage());
            System.out.println("[Stripe] Open this URL manually: " + url);
        }
    }
}
