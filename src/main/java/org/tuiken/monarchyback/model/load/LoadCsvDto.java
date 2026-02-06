package org.tuiken.monarchyback.model.load;

import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class LoadCsvDto {
    String thronesPath;
    String monarchsPath;
    String mothersPath;
    String fathersPath;
    String reignsPath;
    String firstsPath;
}
