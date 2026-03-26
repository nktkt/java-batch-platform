package com.example.batch.batch.processor;

import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.common.exception.RecordValidationException;
import java.util.HashSet;
import java.util.Set;
import com.example.batch.service.CsvRecordValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.ItemProcessor;

/**
 * CSV 1 行を業務検証済みのステージングモデルへ変換する Processor。
 */
@RequiredArgsConstructor
public class CsvImportProcessor implements ItemProcessor<RawCsvRecord, StagingCustomerRecord> {

    private final CsvRecordValidationService validationService;
    private final Set<String> recordIds = new HashSet<>();

    @Override
    public StagingCustomerRecord process(RawCsvRecord item) {
        StagingCustomerRecord record = validationService.validateAndMap(item);
        if (!recordIds.add(record.recordId())) {
            throw new RecordValidationException("同一ファイル内でrecord_idが重複しています。", item.lineNumber(), "record_id", item.rawText());
        }
        return record;
    }
}
