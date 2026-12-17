package com.weddingevent.admin.contract;

import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.ContractEvent;
import com.weddingevent.common.domain.User;
import com.weddingevent.common.repository.ContractEventRepository;
import com.weddingevent.common.repository.UserRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Writes "who did what" on a contract (CR-21), in the transaction of the change itself. */
@Component
public class ContractHistory {

    private final ContractEventRepository events;
    private final UserRepository users;

    public ContractHistory(ContractEventRepository events, UserRepository users) {
        this.events = events;
        this.users = users;
    }

    public void add(Contract contract, String description) {
        events.save(new ContractEvent(contract, caller(), description));
    }

    /** The signed-in account; null for the customer on the public page and for demo data */
    public User caller() {
        UUID id = CurrentUser.idOrNull();
        return id == null ? null : users.getReferenceById(id);
    }
}
