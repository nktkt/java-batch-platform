package com.example.batch.infra.mail;

import java.nio.file.Path;
import java.util.List;

public interface ReportNotificationGateway {

    void sendReport(List<Path> attachments);
}
