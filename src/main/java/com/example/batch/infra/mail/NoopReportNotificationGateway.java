package com.example.batch.infra.mail;

import java.nio.file.Path;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NoopReportNotificationGateway implements ReportNotificationGateway {

    @Override
    public void sendReport(List<Path> attachments) {
        log.info("レポート送信は未実施です。将来拡張用インターフェースのみ提供しています。attachments={}", attachments);
    }
}
