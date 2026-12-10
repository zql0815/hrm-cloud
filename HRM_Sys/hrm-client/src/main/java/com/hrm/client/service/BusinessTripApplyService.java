package com.hrm.client.service;

import com.hrm.common.entity.BusinessTripApply;

import java.util.List;

public interface BusinessTripApplyService {
    void add(BusinessTripApply businessTripApply);

    void edit(BusinessTripApply businessTripApply);

    BusinessTripApply getById(Long id);

    List<BusinessTripApply> getAll();

    void deleteById(Long id);

    List<BusinessTripApply> getMine(Long userId);

    void archive(Long id);

    void autoArchiveEndedTrips();

    List<BusinessTripApply> getPendingTripsReminder();

    List<BusinessTripApply> getUpcomingTripReminder();
}