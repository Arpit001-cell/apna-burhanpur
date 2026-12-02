package com.apnaburhanpur.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.entity.Business;
import com.apnaburhanpur.entity.BusinessStatus;
import com.apnaburhanpur.repository.BusinessRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SitemapService {

    private final BusinessRepository businessRepository;

    @Value("${app.base-url}")
    private String baseUrl;

    @Transactional(readOnly = true)
    public String buildSitemap() {
        List<Business> live = businessRepository.findByStatusOrderByCreatedAtAsc(BusinessStatus.LIVE);

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        live.stream().map(b -> b.getCity().getSlug()).distinct()
                .forEach(city -> sb.append(url(baseUrl + "/" + city)));

        for (Business b : live) {
            String category = b.getCategory() != null ? b.getCategory().getSlug() : "other";
            sb.append(url(baseUrl + "/" + b.getCity().getSlug() + "/" + category + "/" + b.getSlug()));
        }

        sb.append("</urlset>");
        return sb.toString();
    }

    private String url(String loc) {
        return "  <url><loc>" + loc + "</loc></url>\n";
    }
}