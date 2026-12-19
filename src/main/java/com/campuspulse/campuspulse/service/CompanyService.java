package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.CompanyDtos;
import com.campuspulse.campuspulse.entity.Company;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.exception.ConflictException;
import com.campuspulse.campuspulse.exception.NotFoundException;
import com.campuspulse.campuspulse.repository.CompanyRepository;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.PlacementDriveRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CompanyService {

    private final CompanyRepository companies;
    private final PlacementDriveRepository drives;
    private final JobApplicationRepository applications;
    private final DtoMapper mapper;

    public CompanyService(CompanyRepository companies, PlacementDriveRepository drives,
                          JobApplicationRepository applications, DtoMapper mapper) {
        this.companies = companies;
        this.drives = drives;
        this.applications = applications;
        this.mapper = mapper;
    }

    public List<CompanyDtos.Response> search(String search) {
        String needle = TextUtil.lower(search);
        return companies.findAll().stream()
                .filter(c -> needle.isEmpty()
                        || TextUtil.contains(c.getName(), needle)
                        || TextUtil.contains(c.getIndustry(), needle)
                        || TextUtil.contains(c.getDescription(), needle))
                .sorted(Comparator.comparing((Company c) -> c.getName().toLowerCase(Locale.ROOT)))
                .map(c -> mapper.company(c, drives.countByCompanyId(c.getId())))
                .collect(Collectors.toList());
    }

    public CompanyDtos.Response get(Long id) {
        Company c = find(id);
        return mapper.company(c, drives.countByCompanyId(id));
    }

    @Transactional
    public CompanyDtos.Response create(CompanyDtos.Request r) {
        String name = r.name().trim();
        if (companies.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A company named \"" + name + "\" already exists");
        }
        Company c = new Company();
        copy(c, r);
        companies.save(c);
        return mapper.company(c, 0);
    }

    @Transactional
    public CompanyDtos.Response update(Long id, CompanyDtos.Request r) {
        Company c = find(id);
        String name = r.name().trim();
        companies.findByNameIgnoreCase(name).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new ConflictException("A company named \"" + name + "\" already exists");
            }
        });
        copy(c, r);
        companies.save(c);
        return mapper.company(c, drives.countByCompanyId(id));
    }

    /** A company that still has drives needs force=true, which removes its drives and their applications too. */
    @Transactional
    public void delete(Long id, boolean force) {
        Company c = find(id);
        List<PlacementDrive> companyDrives = drives.findByCompanyId(id);
        if (!companyDrives.isEmpty() && !force) {
            throw new ConflictException("This company has " + companyDrives.size() + " placement drive(s). Deleting will remove them and their applications.");
        }
        for (PlacementDrive d : companyDrives) {
            List<JobApplication> apps = applications.findByDriveId(d.getId());
            applications.deleteAll(apps);
        }
        drives.deleteAll(companyDrives);
        companies.delete(c);
    }

    private Company find(Long id) {
        return companies.findById(id).orElseThrow(() -> new NotFoundException("Company not found: " + id));
    }

    private void copy(Company c, CompanyDtos.Request r) {
        c.setName(r.name().trim());
        c.setWebsite(TextUtil.clean(r.website()));
        c.setDescription(TextUtil.clean(r.description()));
        c.setIndustry(r.industry().trim());
    }
}
