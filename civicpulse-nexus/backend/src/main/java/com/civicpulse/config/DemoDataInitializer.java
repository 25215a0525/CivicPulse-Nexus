package com.civicpulse.config;

import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoDataInitializer implements CommandLineRunner {
    private final CitizenRepository citizens;
    private final DepartmentRepository departments;
    private final GrievanceRepository grievances;
    private final GrievanceHistoryRepository history;
    private final CitizenServiceRepository services;
    private final MunicipalApplicationRepository applications;
    private final ApplicationDocumentRepository documents;
    private final WorkflowHistoryRepository workflow;
    private final CertificateRepository certificates;
    private final PermitRepository permits;
    private final LicenseRepository licenses;
    private final BusinessRepository businesses;
    private final AdministratorRepository administrators;

    public DemoDataInitializer(CitizenRepository citizens, DepartmentRepository departments, GrievanceRepository grievances,
                               GrievanceHistoryRepository history, CitizenServiceRepository services,
                               MunicipalApplicationRepository applications, ApplicationDocumentRepository documents,
                               WorkflowHistoryRepository workflow, CertificateRepository certificates,
                               PermitRepository permits, LicenseRepository licenses, BusinessRepository businesses,
                               AdministratorRepository administrators) {
        this.citizens = citizens; this.departments = departments; this.grievances = grievances;
        this.history = history; this.services = services; this.applications = applications;
        this.documents = documents; this.workflow = workflow; this.certificates = certificates;
        this.permits = permits; this.licenses = licenses; this.businesses = businesses;
        this.administrators = administrators;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List.of("Water Dept", "Electricity Dept", "Roads & Infrastructure", "Sanitation Dept", "Drainage Dept", "Public Safety Dept")
            .forEach(name -> departments.findByName(name).orElseGet(() -> departments.save(new Department(name, officerFor(name)))));
        List.of("Citizen Services", "Revenue Dept", "Municipal Registry", "Licensing Dept")
            .forEach(name -> departments.findByName(name).orElseGet(() -> departments.save(new Department(name, officerFor(name)))));
        seedServices();
        seedAdministrators();
        seedMilestoneTwo();
        Citizen citizen = citizens.findById("CTZ-2024-1247").orElseGet(() -> citizens.save(new Citizen(
            "CTZ-2024-1247", "Ramesh Kumar", LocalDate.of(1985, 4, 12), "Male", "+91 98765 43210",
            "ramesh.kumar@example.com", "24 Sector 5, Civic Nagar", 12, true)));
        if (grievances.findById("GRV-2024-847").isEmpty()) {
            LocalDateTime created = LocalDateTime.of(2026, 6, 13, 10, 0);
            Grievance grievance = new Grievance();
            grievance.setId("GRV-2024-847");
            grievance.setCitizen(citizen);
            grievance.setDepartment(departments.findByName("Water Dept").orElseThrow());
            grievance.setCategory("Water Supply");
            grievance.setDescription("No water supply for 3 days");
            grievance.setLocation("Sector 5");
            grievance.setSeverity("High");
            grievance.setStatus("In Progress");
            grievance.setSlaDeadline(LocalDate.of(2026, 6, 15));
            grievance.setEscalationLevel(1);
            grievance.setResolutionDetails("Pipe repair scheduled");
            grievance.setEta("6 hours");
            grievance.setCreatedAt(created);
            grievance.setUpdatedAt(created);
            grievance.setAssignedAt(created);
            grievance.setSample(true);
            grievance = grievances.save(grievance);
            history.save(new GrievanceHistory(grievance, "Grievance submitted", "No water supply for 3 days", "Submitted", created));
            history.save(new GrievanceHistory(grievance, "Assigned to Water Dept", "Department officer assigned for review.", "In Progress", created.plusHours(1)));
            history.save(new GrievanceHistory(grievance, "Repair scheduled", "Pipe repair scheduled · ETA 6 hours.", "In Progress", created.plusHours(3)));
        }
    }

    private void seedServices() {
        List<CitizenService> defaults = List.of(
            new CitizenService("Birth Certificate", "Certificates", "Apply for a certified copy of a birth record.", "5 working days", "certificate"),
            new CitizenService("Death Certificate", "Certificates", "Apply for an official death certificate.", "5 working days", "certificate"),
            new CitizenService("Income Certificate", "Certificates", "Request an income eligibility certificate.", "7 working days", "certificate"),
            new CitizenService("Residence Certificate", "Certificates", "Request proof of residential status.", "5 working days", "certificate"),
            new CitizenService("Trade License", "Licenses", "Apply for or renew a municipal trade license.", "10 working days", "property"),
            new CitizenService("Municipal Permit", "Permits", "Apply for building, event, road or business permits.", "15 working days", "property"),
            new CitizenService("Water Connection", "Utilities", "Request a new municipal water connection.", "10 working days", "water"),
            new CitizenService("Property Tax Certificate", "Property", "Request a property tax payment certificate.", "3 working days", "property"),
            new CitizenService("Waste Collection", "Sanitation", "Request or update residential waste collection.", "2 working days", "waste")
        );
        defaults.forEach(service -> services.findByName(service.getName()).orElseGet(() -> services.save(service)));
    }
    private void seedAdministrators() {
        administrators.findByUsername("municipal-admin").orElseGet(() ->
            administrators.save(new Administrator("municipal-admin", "Municipal Admin", "SUPER_ADMIN")));
    }
    private void seedMilestoneTwo() {
        if (!applications.findById("APP-2024-1247").isEmpty()) return;

        Citizen priya = citizens.findById("CTZ-2026-1001").orElseGet(() -> citizens.save(new Citizen(
            "CTZ-2026-1001", "Priya Sharma", LocalDate.of(1994, 8, 19), "Female", "+91 98111 22001",
            "priya.sharma@example.com", "18 Civil Lines, Ward 7", 7, true)));
        CitizenService birth = services.findByName("Birth Certificate").orElseThrow();
        Department registry = departments.findByName("Municipal Registry").orElseThrow();

        MunicipalApplication priyaApp = new MunicipalApplication();
        priyaApp.setId("APP-2024-1247"); priyaApp.setCitizen(priya); priyaApp.setService(birth);
        priyaApp.setDepartment(registry); priyaApp.setApplicantName("Priya Sharma"); priyaApp.setMobile(priya.getPhoneNumber());
        priyaApp.setEmail(priya.getEmail()); priyaApp.setAddress(priya.getAddress()); priyaApp.setWard(7);
        priyaApp.setDescription("Birth certificate application for Aarav."); priyaApp.setApplicationDate(LocalDate.of(2026, 5, 15));
        priyaApp.setChildName("Aarav"); priyaApp.setChildDateOfBirth(LocalDate.of(2026, 5, 15));
        priyaApp.setStatus("Approved"); priyaApp.setWorkflowStage("Certificate/Permit Generation");
        priyaApp.setRemarks("Verified and approved for certificate generation."); priyaApp.setSample(true);
        priyaApp.setCreatedAt(LocalDateTime.of(2026, 5, 15, 9, 30));
        priyaApp = applications.save(priyaApp);

        for (String type : List.of("Aadhaar Card", "Hospital Record")) {
            ApplicationDocument document = new ApplicationDocument();
            document.setApplication(priyaApp); document.setDocumentType(type);
            document.setFileName(type.toLowerCase().replace(" ", "-") + "-priya.pdf");
            document.setContentType("application/pdf"); document.setFileSize(245000L);
            document.setStatus("Verified"); document.setUploadedAt(LocalDateTime.of(2026, 5, 15, 10, 0));
            document.setVerifiedAt(LocalDateTime.of(2026, 5, 15, 11, 0));
            documents.save(document);
        }
        workflow.save(new WorkflowHistory(priyaApp, "Submitted", "Application submitted", "Application received.", "Citizen Portal"));
        workflow.save(new WorkflowHistory(priyaApp, "Document Verification", "Documents verified", "Aadhaar and hospital record verified.", "Municipal Admin"));
        workflow.save(new WorkflowHistory(priyaApp, "Approved", "Approved", "Certificate approved.", "Municipal Admin"));
        workflow.save(new WorkflowHistory(priyaApp, "Generated", "Certificate generated", "BC-2024-1247 generated.", "Municipal Admin"));

        Certificate birthCertificate = new Certificate();
        birthCertificate.setApplication(priyaApp); birthCertificate.setCertificateNumber("BC-2024-1247");
        birthCertificate.setCertificateType("Birth Certificate"); birthCertificate.setIssueDate(LocalDate.of(2026, 6, 15));
        birthCertificate.setIssuingAuthority("Municipal Corporation Administration");
        birthCertificate.setDigitalSignature("Signed by Municipal Admin");
        birthCertificate.setVerificationCode("CPN-BC1247-2026");
        certificates.save(birthCertificate);

        String[] names = {"Anita Verma", "Kiran Rao", "Mohammed Faisal", "Neha Gupta", "Rahul Singh",
                          "Sanjana Iyer", "Arjun Mehta", "Divya Nair", "Vikram Das", "Meera Joshi"};
        String[] servicesNames = {"Income Certificate", "Residence Certificate", "Birth Certificate", "Income Certificate",
                                  "Municipal Permit", "Trade License", "Residence Certificate", "Birth Certificate",
                                  "Income Certificate", "Residence Certificate"};
        String[] statuses = {"Submitted", "Under Verification", "Department Review", "Approved", "Pending Approval",
                             "Submitted", "Rejected", "Under Verification", "Approved", "Pending Approval"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            String citizenId = "CTZ-DEMO-" + (1002 + i);
            Citizen citizen = citizens.findById(citizenId).orElseGet(() -> citizens.save(new Citizen(
                citizenId, names[index], LocalDate.of(1988 + index % 8, 1 + index % 11, 1 + index % 25), index % 2 == 0 ? "Female" : "Male",
                "+91 90000 " + String.format("%05d", 1000 + index), names[index].toLowerCase().replace(" ", ".") + "@example.com",
                (20 + index) + " Municipal Colony, Ward " + (3 + index % 10), 3 + index % 10, true)));
            CitizenService type = services.findByName(servicesNames[index]).orElseThrow();
            MunicipalApplication app = new MunicipalApplication();
            app.setId("APP-DEMO-" + String.format("%04d", 2001 + i)); app.setCitizen(citizen); app.setService(type);
            app.setDepartment(departments.findByName(i % 2 == 0 ? "Municipal Registry" : "Licensing Dept").orElseThrow());
            app.setApplicantName(names[i]); app.setMobile(citizen.getPhoneNumber()); app.setEmail(citizen.getEmail());
            app.setAddress(citizen.getAddress()); app.setWard(citizen.getWardNumber());
            app.setDescription("Demonstration " + type.getName() + " application."); app.setApplicationDate(LocalDate.of(2026, 5, 20 + i % 9));
            app.setStatus(statuses[i]); app.setWorkflowStage(statuses[i]);
            app.setChildName(type.getName().equals("Birth Certificate") ? "Child " + (i + 1) : null);
            app.setChildDateOfBirth(type.getName().equals("Birth Certificate") ? LocalDate.of(2026, 5, 10 + i) : null);
            app.setSample(true); app.setCreatedAt(LocalDateTime.of(2026, 6, 1 + i % 15, 9 + i % 8, 0));
            app = applications.save(app);
            workflow.save(new WorkflowHistory(app, "Submitted", "Application submitted", "Demo application received.", "Citizen Portal"));
        }

        String[] permitTypes = {"Building Permit", "Trade Permit", "Business Establishment Permit", "Road Occupancy Permit", "Event Permit"};
        for (int i = 0; i < permitTypes.length; i++) {
            Permit permit = new Permit();
            permit.setPermitNumber("PMT-2026-" + String.format("%04d", 3001 + i));
            permit.setPermitType(permitTypes[i]); permit.setBusinessName(i % 2 == 0 ? "Civic Retail " + (i + 1) : null);
            permit.setStatus(i == 0 ? "Approved" : i == 3 ? "Renewal Required" : "Submitted");
            permit.setIssueDate(i == 0 ? LocalDate.of(2026, 6, 1) : null);
            permit.setExpiryDate(i == 0 ? LocalDate.of(2027, 6, 1) : null);
            permit.setIssuedBy("Municipal Corporation");
            permits.save(permit);
        }

        Citizen licenseOwner = citizens.findById("CTZ-DEMO-1002").orElse(priya);
        for (int i = 0; i < 5; i++) {
            Business business = businesses.save(new Business(licenseOwner, "Sharma Enterprises " + (i + 1),
                "Shop " + (i + 1) + ", Central Market, Ward " + (i + 3), i + 3));
            License license = new License();
            license.setLicenseNumber("LIC-2026-" + String.format("%04d", 4001 + i));
            license.setBusiness(business); license.setLicenseType("Trade License");
            license.setIssueDate(LocalDate.of(2026, 1, 1).plusMonths(i));
            license.setExpiryDate(LocalDate.of(2027, 1, 1).plusMonths(i));
            license.setStatus(i == 2 ? "Expiring Soon" : i == 4 ? "Expired" : "Active");
            licenses.save(license);
        }
    }
    private String officerFor(String department) {
        return switch (department) {
            case "Water Dept" -> "Water Department Officer";
            case "Electricity Dept" -> "Electricity Department Officer";
            case "Roads & Infrastructure" -> "Roads Department Officer";
            case "Sanitation Dept" -> "Sanitation Department Officer";
            case "Drainage Dept" -> "Drainage Department Officer";
            default -> "Public Safety Officer";
        };
    }
}
