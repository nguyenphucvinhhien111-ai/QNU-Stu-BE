package vn.edu.qnu.studio.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.qnu.studio.entity.NotificationEmail;
import vn.edu.qnu.studio.entity.StudioRequest;
import vn.edu.qnu.studio.repository.NotificationEmailRepository;

import java.util.ArrayList;
import java.util.List;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final NotificationEmailRepository emailRepository;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.backend-url}")
    private String backendUrl;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender, NotificationEmailRepository emailRepository) {
        this.mailSender = mailSender;
        this.emailRepository = emailRepository;
    }

    @Async
    public void sendConfirmationToGuest(StudioRequest req) {
        String html = """
                <div style="font-family: Arial, sans-serif; color: #222; line-height: 1.6; max-width: 600px;">
                  <p>Chào %s,</p>
                  <p>Yêu cầu đăng ký sử dụng Studio của bạn đã được ghi nhận.</p>
                  <p>Chúng tôi sẽ xem xét và gửi thông báo phản hồi qua email trong thời gian sớm nhất.</p>
                </div>
                """.formatted(req.getFullName());

        sendHtmlEmail(req.getEmail(), "[QNU Studio] Xác nhận đã tiếp nhận yêu cầu", html, null);
    }

    public void sendToType1ForReview(StudioRequest req, MultipartFile[] attachments) {
        List<NotificationEmail> type1Emails = emailRepository.findByTypeAndActiveTrue(1);
        String approveUrl = backendUrl + "/api/requests/approve?token=" + req.getReviewToken();
        String rejectUrl = frontendUrl + "/review?token=" + req.getReviewToken();

        List<AttachmentData> attachmentList = new ArrayList<>();
        if (attachments != null) {
            for (MultipartFile file : attachments) {
                if (file != null && !file.isEmpty()) {
                    try {
                        attachmentList.add(new AttachmentData(file.getOriginalFilename(), file.getBytes()));
                    } catch (Exception e) {
                        System.err.println("Không đọc được file đính kèm: " + e.getMessage());
                    }
                }
            }
        }

        String html = """
                <div style="font-family: Arial, sans-serif; color: #222; line-height: 1.5; max-width: 600px;">
                  <p><strong>Yêu cầu đăng ký sử dụng Studio mới</strong></p>
                  <p>
                    <strong>Họ và tên:</strong> %s<br/>
                    <strong>Email:</strong> %s<br/>
                    <strong>Số điện thoại:</strong> %s<br/>
                    <strong>Khoa - Phòng ban:</strong> %s<br/>
                    <strong>Ngày đăng ký:</strong> %s (%s)<br/>
                    <strong>Mô tả:</strong> %s
                  </p>
                  <div style="margin-top: 16px;">
                    <a href="%s" style="background:#16a34a;color:#fff;padding:8px 16px;text-decoration:none;font-weight:bold;margin-right:8px;">
                      Duyệt
                    </a>
                    <a href="%s" style="background:#dc2626;color:#fff;padding:8px 16px;text-decoration:none;font-weight:bold;">
                      Từ chối
                    </a>
                  </div>
                </div>
                """.formatted(
                req.getFullName(), req.getEmail(), req.getPhone(), req.getDepartment(),
                req.getStartDate(), req.getSession(),
                req.getDescription() != null && !req.getDescription().isBlank() ? req.getDescription() : "(Không có)",
                approveUrl, rejectUrl
        );

        for (NotificationEmail target : type1Emails) {
            sendHtmlEmail(target.getEmail(), "[QNU Studio] Yêu cầu mới - " + req.getFullName(), html, attachmentList);
        }
        if (type1Emails.isEmpty()) {
            System.out.println(">>> [WARN] Không có email loại 1 nào đang active. Approve URL: " + approveUrl + " | Reject URL: " + rejectUrl);
        }
    }

    @Async
    public void sendToType2OnApproved(StudioRequest req) {
        List<NotificationEmail> type2Emails = emailRepository.findByTypeAndActiveTrue(2);
        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; border: 1px solid #ddd; padding: 20px;">
                  <h2 style="color: #16a34a;">Yêu cầu sử dụng Studio ĐÃ ĐƯỢC DUYỆT</h2>
                  <p><strong>Họ và tên:</strong> %s</p>
                  <p><strong>Email:</strong> %s</p>
                  <p><strong>Số điện thoại:</strong> %s</p>
                  <p><strong>Khoa - Phòng ban:</strong> %s</p>
                  <p><strong>Ngày đăng ký:</strong> %s (%s)</p>
                  <p><strong>Mô tả:</strong> %s</p>
                </div>
                """.formatted(
                req.getFullName(), req.getEmail(), req.getPhone(), req.getDepartment(),
                req.getStartDate(), req.getSession(),
                req.getDescription() != null && !req.getDescription().isBlank() ? req.getDescription() : "(Không có)"
        );

        for (NotificationEmail target : type2Emails) {
            sendHtmlEmail(target.getEmail(), "[QNU Studio] Đã duyệt lịch - " + req.getFullName(), html, null);
        }
    }

    @Async
    public void sendRejectionToGuest(StudioRequest req) {
        String html = """
                <div style="font-family: Arial, sans-serif; color: #222; line-height: 1.6; max-width: 600px;">
                  <p>Chào %s,</p>
                  <p>Yêu cầu đăng ký sử dụng Studio ngày <strong>%s</strong> (%s) của bạn đã bị từ chối.</p>
                  <p><strong>Lý do:</strong> %s</p>
                </div>
                """.formatted(
                req.getFullName(), req.getStartDate(), req.getSession(),
                req.getRejectReason()
        );

        sendHtmlEmail(req.getEmail(), "[QNU Studio] Yêu cầu đăng ký bị từ chối", html, null);
    }

    private void sendHtmlEmail(String to, String subject, String htmlContent, List<AttachmentData> attachments) {
        if (!mailEnabled) {
            System.out.println("=== [MOCK EMAIL] ===");
            System.out.println("To: " + to);
            System.out.println("Subject: " + subject);
            if (attachments != null && !attachments.isEmpty()) {
                attachments.forEach(a -> System.out.println("Attachment: " + a.fileName() + " (" + a.bytes().length + " bytes)"));
            }
            System.out.println("Content: " + htmlContent.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim());
            System.out.println("====================");
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            if (attachments != null) {
                for (AttachmentData a : attachments) {
                    helper.addAttachment(a.fileName(), new ByteArrayResource(a.bytes()));
                }
            }
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("Lỗi gửi email tới " + to + ": " + e.getMessage());
        }
    }

    private record AttachmentData(String fileName, byte[] bytes) {}
}

