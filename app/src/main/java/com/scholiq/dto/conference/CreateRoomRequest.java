package com.scholiq.dto.conference;

import com.google.gson.annotations.SerializedName;

import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Setter
@Getter
public class CreateRoomRequest {
    private Long schoolId;
    private String name;
    private String description;
    private String session;
    private String className;
    private String section;
    private String scheduledStartTime;
    private String scheduledEndTime;
    private boolean active;
    private String createdBy;
    private RecurringDetails recurring;

    public CreateRoomRequest(Long schoolId, String name, String description, String session,
                             String className, String section, String scheduledStartTime,
                             String scheduledEndTime, boolean active, String createdBy,
                             RecurringDetails recurring) {
        this.schoolId = schoolId;
        this.name = name;
        this.description = description;
        this.session = session;
        this.className = className;
        this.section = section;
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledEndTime;
        this.active = active;
        this.createdBy = createdBy;
        this.recurring = recurring;
    }

    public static class RecurringDetails {
        @SerializedName("isRecurring")
        private boolean isRecurring;
        private List<String> days;
        private String endDate;

        public RecurringDetails(boolean isRecurring, List<String> days, String endDate) {
            this.isRecurring = isRecurring;
            this.days = days;
            this.endDate = endDate;
        }
    }

    public static class Builder {
        private Long schoolId;
        private String name;
        private String description;
        private String session;
        private String className;
        private String section;
        private String scheduledStartTime;
        private String scheduledEndTime;
        private boolean active = true;
        private String createdBy;
        private RecurringDetails recurring;

        public Builder schoolId(Long schoolId) {
            this.schoolId = schoolId;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder session(String session) {
            this.session = session;
            return this;
        }

        public Builder className(String className) {
            this.className = className;
            return this;
        }

        public Builder section(String section) {
            this.section = section;
            return this;
        }

        public Builder scheduledStartTime(String scheduledStartTime) {
            this.scheduledStartTime = scheduledStartTime;
            return this;
        }

        public Builder scheduledEndTime(String scheduledEndTime) {
            this.scheduledEndTime = scheduledEndTime;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder createdBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public Builder recurring(boolean isRecurring, List<String> days, String endDate) {
            this.recurring = new RecurringDetails(isRecurring, days, endDate);
            return this;
        }

        public CreateRoomRequest build() {
            return new CreateRoomRequest(schoolId, name, description, session,
                    className, section, scheduledStartTime, scheduledEndTime,
                    active, createdBy, recurring);
        }
    }
}
