package fu.cinema.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VNPayConfigTest {

    @AfterEach
    void resetStaticFields() {
        VNPayConfig.vnp_TmnCode = "";
        VNPayConfig.vnp_HashSecret = "";
        VNPayConfig.vnp_PayUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
        VNPayConfig.vnp_ReturnUrl = "http://localhost:8080/payment/vnpay-return";
    }

    @Test
    void settersShouldPopulateStaticFieldsFromProperties() {
        VNPayConfig config = new VNPayConfig();
        config.setVnpTmnCode("TMN_TEST");
        config.setVnpHashSecret("SECRET_TEST");
        config.setVnpPayUrl("https://sandbox.vnpayment.vn/pay");
        config.setVnpReturnUrl("https://cinema.example.com/payment/vnpay-return");

        assertEquals("TMN_TEST", VNPayConfig.vnp_TmnCode);
        assertEquals("SECRET_TEST", VNPayConfig.vnp_HashSecret);
        assertEquals("https://sandbox.vnpayment.vn/pay", VNPayConfig.vnp_PayUrl);
        assertEquals("https://cinema.example.com/payment/vnpay-return", VNPayConfig.vnp_ReturnUrl);
    }

    @Test
    void hashAllFieldsShouldBeDeterministicRegardlessOfKeyOrder() {
        VNPayConfig config = new VNPayConfig();
        config.setVnpHashSecret("MY_TEST_SECRET_KEY");

        Map<String, String> map1 = new LinkedHashMap<>();
        map1.put("vnp_Amount", "10000000");
        map1.put("vnp_TxnRef", "123_999");
        map1.put("vnp_Command", "pay");

        Map<String, String> map2 = new HashMap<>();
        map2.put("vnp_Command", "pay");
        map2.put("vnp_Amount", "10000000");
        map2.put("vnp_TxnRef", "123_999");

        String hash1 = VNPayConfig.hashAllFields(map1);
        String hash2 = VNPayConfig.hashAllFields(map2);

        assertEquals(128, hash1.length());
        assertEquals(hash1, hash2);
    }

    @Test
    void getIpAddressShouldPreferForwardedHeaderThenRemoteAddr() {
        MockHttpServletRequest forwardedReq = new MockHttpServletRequest();
        forwardedReq.addHeader("X-FORWARDED-FOR", "203.0.113.10");
        forwardedReq.setRemoteAddr("127.0.0.1");
        assertEquals("203.0.113.10", VNPayConfig.getIpAddress(forwardedReq));

        MockHttpServletRequest directReq = new MockHttpServletRequest();
        directReq.setRemoteAddr("192.168.1.5");
        assertEquals("192.168.1.5", VNPayConfig.getIpAddress(directReq));
    }
}
