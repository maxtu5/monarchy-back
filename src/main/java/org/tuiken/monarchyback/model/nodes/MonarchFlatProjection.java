package org.tuiken.monarchyback.model.nodes;

import org.tuiken.monarchyback.model.enums.Gender;
import org.tuiken.monarchyback.model.enums.PersonStatus;

import java.time.LocalDate;

public interface MonarchFlatProjection {
    String getUuid();
    String getUrl();
    String getName();
    String getDescription();
    Gender getGender();
    LocalDate getBirth();
    LocalDate getDeath();
    PersonStatus getStatus();
    String getImageUrl();
    String getImageCaption();
}

