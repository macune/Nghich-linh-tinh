package fu.cinema.service;

import fu.cinema.service.impl.EmailServiceImpl;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender javaMailSender;

    @Test
    void shouldSkipSendingGracefullyWhenMailUsernameIsNotConfigured() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("app.base-url", "https://cinema.example.com")
                .withProperty("spring.mail.username", "");

        EmailServiceImpl service = new EmailServiceImpl(javaMailSender, env);
        service.sendVerificationEmail("user@example.com", "tok123");
        service.sendResetPasswordEmail("user@example.com", "tok456");

        verifyNoInteractions(javaMailSender);
    }

    @Test
    void shouldUseConfiguredAppBaseUrlWithoutTrailingSlashInVerificationEmail() throws Exception {
        MockEnvironment env = new MockEnvironment()
                .withProperty("app.base-url", "https://cinema.example.com/")
                .withProperty("spring.mail.username", "noreply@example.com");

        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        EmailServiceImpl service = new EmailServiceImpl(javaMailSender, env);
        service.sendVerificationEmail("user@example.com", "verify-abc");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(captor.capture());

        String html = extractHtmlBody(captor.getValue());
        assertTrue(html.contains("https://cinema.example.com/verify-email?token=verify-abc"));
        assertFalse(html.contains("localhost:8080"));
    }

    @Test
    void shouldUseConfiguredAppBaseUrlInResetPasswordEmail() throws Exception {
        MockEnvironment env = new MockEnvironment()
                .withProperty("app.base-url", "https://cinema.example.com")
                .withProperty("spring.mail.username", "noreply@example.com");

        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        EmailServiceImpl service = new EmailServiceImpl(javaMailSender, env);
        service.sendResetPasswordEmail("user@example.com", "reset-xyz");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(captor.capture());

        String html = extractHtmlBody(captor.getValue());
        assertTrue(html.contains("https://cinema.example.com/reset-password?token=reset-xyz"));
        assertFalse(html.contains("localhost:8080"));
    }

    private String extractHtmlBody(MimeMessage message) throws Exception {
        Object content = message.getContent();
        if (content instanceof MimeMultipart multipart) {
            return extractFromMultipart(multipart);
        }
        return String.valueOf(content);
    }

    private String extractFromMultipart(MimeMultipart multipart) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < multipart.getCount(); i++) {
            Object partContent = multipart.getBodyPart(i).getContent();
            if (partContent instanceof MimeMultipart nested) {
                sb.append(extractFromMultipart(nested));
            } else {
                sb.append(partContent);
            }
        }
        return sb.toString();
    }
}
