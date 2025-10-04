package com.foodshare.controller;

import com.foodshare.model.Donation;
import com.foodshare.model.Request;
import com.foodshare.dto.DonationDto;
import com.foodshare.dto.RequestDto;
import com.foodshare.repository.DonationRepository;
import com.foodshare.repository.UserRepository;
import com.foodshare.repository.RequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpSession;
import java.util.Map;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class FoodController {

    private final DonationRepository donationRepository;
    private final RequestRepository requestRepository;
    private final UserRepository userRepository;

    @Autowired
    public FoodController(DonationRepository donationRepository, RequestRepository requestRepository, UserRepository userRepository) {
        this.donationRepository = donationRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
    }

    // Backwards-compatible constructor for tests or callers that don't provide a UserRepository
    public FoodController(DonationRepository donationRepository, RequestRepository requestRepository) {
        this(donationRepository, requestRepository, null);
    }

    @GetMapping("/donations")
    public List<DonationDto> getDonations() {
        return donationRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @PostMapping("/donations")
    public ResponseEntity<DonationDto> addDonation(@Valid @RequestBody DonationDto donationDto) {
        Donation donation = fromDto(donationDto);
        donation.setTimestamp(Instant.now());
        if (donation.getExpiry() == null) donation.setExpiry(LocalDate.now());
        Donation saved = donationRepository.save(donation);
        return new ResponseEntity<>(toDto(saved), HttpStatus.CREATED);
    }

    @GetMapping("/requests")
    public List<RequestDto> getRequests() {
        return requestRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @PostMapping("/requests")
    public ResponseEntity<RequestDto> addRequest(@Valid @RequestBody RequestDto reqDto) {
        Request req = fromDto(reqDto);
        req.setTimestamp(Instant.now());
        if (req.getExpiry() == null) req.setExpiry(LocalDate.now());
        Request saved = requestRepository.save(req);
        return new ResponseEntity<>(toDto(saved), HttpStatus.CREATED);
    }

    // Simple matching endpoint: returns donations that match any request's name and location and are not expired
    @GetMapping("/matches")
    public List<DonationDto> getMatches() {
        List<Request> allRequests = requestRepository.findAll();
        List<Donation> allDonations = donationRepository.findAll();
        LocalDate today = LocalDate.now();
        List<Donation> matches = new ArrayList<>();

        for (Request r : allRequests) {
            for (Donation d : allDonations) {
                if (d.getName() == null || r.getName() == null) continue;
                boolean nameMatch = d.getName().equalsIgnoreCase(r.getName());
                boolean locationMatch = r.getLocation() == null || r.getLocation().isBlank() || d.getLocation() == null
                        || d.getLocation().equalsIgnoreCase(r.getLocation());
                boolean notExpired = d.getExpiry() == null || !d.getExpiry().isBefore(today);
                if (nameMatch && locationMatch && notExpired) {
                    matches.add(d);
                }
            }
        }
        // optionally remove duplicates if multiple requests match the same donation
        return matches.stream().distinct().map(this::toDto).collect(Collectors.toList());
    }

    // return donations that belong to the signed-in user (by matching contact)
    @GetMapping("/donations/mine")
    public ResponseEntity<?> myDonations(HttpSession session) {
    Object username = session.getAttribute("username");
    if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","not authenticated"));
    var userOpt = userRepository.findByUsername(username.toString());
    if (userOpt.isEmpty()) return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error","user not found"));
    var u = userOpt.get();
    var list = donationRepository.findAll().stream()
        .filter(d -> d.getContact() != null && d.getContact().equals(u.getContact()))
        .map(this::toDto).collect(Collectors.toList());
    return ResponseEntity.ok(list);
    }

    @DeleteMapping("/donations/{id}")
    public ResponseEntity<?> deleteDonation(@PathVariable Long id, HttpSession session) {
        Object username = session.getAttribute("username");
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","not authenticated"));
        var userOpt = userRepository.findByUsername(username.toString());
        if (userOpt.isEmpty()) return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error","user not found"));
        var donationOpt = donationRepository.findById(id);
        if (donationOpt.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error","donation not found"));
        var donation = donationOpt.get();
        if (donation.getContact() == null || !donation.getContact().equals(userOpt.get().getContact())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error","forbidden"));
        }
        donationRepository.delete(donation);
        return ResponseEntity.ok(Map.of("status","deleted"));
    }

    @PutMapping("/donations/{id}")
    public ResponseEntity<?> updateDonation(@PathVariable Long id, @RequestBody DonationDto dto, HttpSession session) {
        Object username = session.getAttribute("username");
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","not authenticated"));
        var userOpt = userRepository.findByUsername(username.toString());
        if (userOpt.isEmpty()) return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error","user not found"));
        var donationOpt = donationRepository.findById(id);
        if (donationOpt.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error","donation not found"));
        var donation = donationOpt.get();
        if (donation.getContact() == null || !donation.getContact().equals(userOpt.get().getContact())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error","forbidden"));
        }
        // apply editable fields
        donation.setName(dto.getName());
        donation.setQuantity(dto.getQuantity());
        donation.setExpiry(dto.getExpiry());
        donation.setLocation(dto.getLocation());
        donationRepository.save(donation);
        return ResponseEntity.ok(toDto(donation));
    }

    // mapping helpers
    private DonationDto toDto(Donation d) {
        DonationDto dto = new DonationDto();
        dto.setId(d.getId());
        dto.setName(d.getName());
        dto.setQuantity(d.getQuantity());
        dto.setContact(d.getContact());
        dto.setExpiry(d.getExpiry());
        dto.setLocation(d.getLocation());
        dto.setTimestamp(d.getTimestamp());
        return dto;
    }

    private Donation fromDto(DonationDto dto) {
        Donation d = new Donation();
        d.setId(dto.getId());
        d.setName(dto.getName());
        d.setQuantity(dto.getQuantity());
        d.setContact(dto.getContact());
        d.setExpiry(dto.getExpiry());
        d.setLocation(dto.getLocation());
        d.setTimestamp(dto.getTimestamp());
        return d;
    }

    private RequestDto toDto(Request r) {
        RequestDto dto = new RequestDto();
        dto.setId(r.getId());
        dto.setName(r.getName());
        dto.setQuantity(r.getQuantity());
        dto.setContact(r.getContact());
        dto.setExpiry(r.getExpiry());
        dto.setLocation(r.getLocation());
        dto.setTimestamp(r.getTimestamp());
        return dto;
    }

    private Request fromDto(RequestDto dto) {
        Request r = new Request();
        r.setId(dto.getId());
        r.setName(dto.getName());
        r.setQuantity(dto.getQuantity());
        r.setContact(dto.getContact());
        r.setExpiry(dto.getExpiry());
        r.setLocation(dto.getLocation());
        r.setTimestamp(dto.getTimestamp());
        return r;
    }
}
