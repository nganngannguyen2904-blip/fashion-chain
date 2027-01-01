package com.fashionchain.repository;

import com.fashionchain.entity.Campaign;
import com.fashionchain.entity.enums.CampaignType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    List<Campaign> findAllByOrderByDisplayOrderAscIdDesc();

    List<Campaign> findByActiveTrueAndCampaignTypeOrderByDisplayOrderAscIdDesc(CampaignType campaignType);

    List<Campaign> findByActiveTrueOrderByDisplayOrderAscIdDesc();
}
