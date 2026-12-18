package com.weddingevent.admin.crm;

import com.weddingevent.admin.contract.ContractHistory;
import com.weddingevent.common.domain.Lead;
import com.weddingevent.common.domain.LeadActivity;
import com.weddingevent.common.domain.enums.ActivityChannel;
import com.weddingevent.common.domain.enums.LeadStage;
import com.weddingevent.common.repository.LeadActivityRepository;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Writes a customer's timeline (CR-25, FN-ADM-CRM-02) in the transaction of the change itself. */
@Component
public class LeadTimeline {

    private static final Map<LeadStage, String> STAGES = Map.of(
            LeadStage.NEW_LEAD, "Mới hỏi",
            LeadStage.IN_CONSULTATION, "Đang tư vấn",
            LeadStage.AWAITING_DEPOSIT, "Chờ cọc",
            LeadStage.IN_PROGRESS, "Đang thực hiện",
            LeadStage.COMPLETED, "Đã hoàn thành",
            LeadStage.LOST, "Đã mất");

    private final LeadActivityRepository activities;
    private final ContractHistory history;

    public LeadTimeline(LeadActivityRepository activities, ContractHistory history) {
        this.activities = activities;
        this.history = history;
    }

    public LeadActivity add(Lead lead, ActivityChannel channel, String content) {
        return activities.save(new LeadActivity(lead, channel, content, history.caller()));
    }

    /** Moves the customer and notes it; {@code why} is null for a move by hand */
    public void moveTo(Lead lead, LeadStage stage, String why) {
        if (lead.getStage() == stage) {
            return;
        }
        add(lead, ActivityChannel.SYSTEM, "Chuyển giai đoạn: " + STAGES.get(lead.getStage()) + " → " + STAGES.get(stage)
                + (why == null ? "" : " (" + why + ")"));
        lead.setStage(stage);
    }
}
