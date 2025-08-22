package com.covid.model;

import java.util.List;
import java.util.Properties;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class EmailService {

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final int SMTP_PORT = 587;
    private static final String USERNAME = "umutemreozdamar1@gmail.com";
    private static final String PASSWORD = "ugek xdgj tyut zpru"; // App password

    @SuppressWarnings("CallToPrintStackTrace")
    public static void sendWarningEmail(List<String> recipients, String country, String date, long cases) {
        if (recipients == null || recipients.isEmpty()) {
            System.err.println("Alıcı listesi boş. E-posta gönderimi iptal edildi.");
            return;
        }

        // Alıcıları alt alta yazan StringBuilder
        StringBuilder recipientListStr = new StringBuilder();
        for (String email : recipients) {
            recipientListStr.append(email).append("\n");
        }

        String subject = "COVID-19 Uyarısı: Yüksek Vaka Sayısı";
        String body = String.format("""
                                    Dikkat! %s tarihinde %s \u00fclkesinde COVID-19 vaka say\u0131s\u0131 50.000 s\u0131n\u0131r\u0131n\u0131 ge\u00e7ti.
                                    Toplam vaka say\u0131s\u0131: %d
                                    
                                    Uyar\u0131 e-postalar\u0131 a\u015fa\u011f\u0131daki adreslere g\u00f6nderildi:
                                    %s""",
            date, country.toUpperCase(), cases, recipientListStr.toString());

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", SMTP_HOST);
        props.put("mail.smtp.port", String.valueOf(SMTP_PORT));

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(USERNAME, PASSWORD);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(USERNAME));

            InternetAddress[] recipientAddresses = recipients.stream()
                .map(email -> {
                    try {
                        return new InternetAddress(email);
                    } catch (MessagingException e) {
                        System.err.println("Geçersiz e-posta adresi: " + email);
                        return null;
                    }
                })
                .filter(addr -> addr != null)
                .toArray(InternetAddress[]::new);

            message.setRecipients(Message.RecipientType.TO, recipientAddresses);
            message.setSubject(subject);
            message.setText(body);

            Transport.send(message);
            System.out.println("Uyarı e-postası başarıyla gönderildi.");
        } catch (MessagingException e) {
            System.err.println("E-posta gönderimi sırasında hata oluştu:");
            e.printStackTrace();
        }
    }
}







