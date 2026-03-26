package com.example.batch.service;

import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.domain.model.StagingCustomerRecord;

public interface CsvRecordValidationService {

    StagingCustomerRecord validateAndMap(RawCsvRecord rawCsvRecord);
}
