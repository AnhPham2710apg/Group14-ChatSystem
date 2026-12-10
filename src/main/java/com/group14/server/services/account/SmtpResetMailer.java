package com.group14.server.services.account;

import com.group14.common.config.AppConfig;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;

/** SMTP submission with required STARTTLS, hostname checks and bounded network waits. */
public final class SmtpResetMailer implements ResetMailer {
    private static String setting(String env,String property,String fallback) {
        String value = System.getenv(env); return value == null ? AppConfig.get(property,fallback) : value;
    }
    @Override public void send(String recipient,String generatedPassword) throws Exception {
        String sender = setting("CHAT_SMTP_USER","mail.sender.email","");
        String password = System.getenv("CHAT_SMTP_PASSWORD");if(password==null)password="";
        String host = setting("CHAT_SMTP_HOST","mail.smtp.host","");
        if (sender.isBlank() || password.isBlank() || password.startsWith("YOUR_") || host.isBlank())
            throw new MessagingException("SMTP is not configured");
        var p = new Properties();
        p.setProperty("mail.smtp.host",host);
        p.setProperty("mail.smtp.port",setting("CHAT_SMTP_PORT","mail.smtp.port","587"));
        p.setProperty("mail.smtp.auth","true"); p.setProperty("mail.smtp.starttls.enable","true");
        p.setProperty("mail.smtp.starttls.required","true"); p.setProperty("mail.smtp.ssl.checkserveridentity","true");
        for (String key : new String[]{"connectiontimeout","timeout","writetimeout"}) p.setProperty("mail.smtp."+key,"10000");
        var session = Session.getInstance(p);
        var message = new MimeMessage(session);
        message.setFrom(new InternetAddress(sender,true));
        message.setRecipient(Message.RecipientType.TO,new InternetAddress(recipient,true));
        message.setSubject("Chat System · Đặt lại mật khẩu","UTF-8");
        message.setText("Mật khẩu chờ: " + generatedPassword
            + "\nĐăng nhập bằng mật khẩu này trong 10 phút để kích hoạt. Mật khẩu hiện tại vẫn có hiệu lực trước khi kích hoạt."
            + "\nNếu bạn không yêu cầu, hãy bỏ qua email này.","UTF-8");
        try (var transport = session.getTransport("smtp")) {
            transport.connect(host,sender,password); transport.sendMessage(message,message.getAllRecipients());
        }
    }
}
