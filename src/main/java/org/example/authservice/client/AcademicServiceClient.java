package org.example.authservice.client;



import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "academic-service", url = "${academic-service.url}")
public interface AcademicServiceClient {

    @GetMapping("/api/academic/subjects/count")
    long getSubjectsCount();
}