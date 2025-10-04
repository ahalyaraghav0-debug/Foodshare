package com.foodshare.controller;

import com.foodshare.model.Donation;
import com.foodshare.model.Request;
import com.foodshare.repository.DonationRepository;
import com.foodshare.repository.RequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class FoodControllerUnitTest {

    @Mock
    private DonationRepository donationRepository;

    @Mock
    private RequestRepository requestRepository;

    private FoodController controller;

    @BeforeEach
    void setUp() {
        controller = new FoodController(donationRepository, requestRepository);
    }

    @Test
    void match_returns_donation_when_name_and_location_match_and_not_expired() {
        Donation d = new Donation();
        d.setId(1L);
        d.setName("Apple");
        d.setLocation("Center");
        d.setExpiry(LocalDate.now().plusDays(1));

        Request r = new Request();
        r.setName("apple"); // case-insensitive
        r.setLocation("Center");

        when(donationRepository.findAll()).thenReturn(List.of(d));
        when(requestRepository.findAll()).thenReturn(List.of(r));

        var matches = controller.getMatches();
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).getName()).isEqualTo("Apple");
    }

    @Test
    void expired_donations_are_excluded() {
        Donation d = new Donation();
        d.setId(2L);
        d.setName("Banana");
        d.setLocation("Any");
        d.setExpiry(LocalDate.now().minusDays(1)); // expired

        Request r = new Request();
        r.setName("Banana");
        r.setLocation("Any");

        when(donationRepository.findAll()).thenReturn(List.of(d));
        when(requestRepository.findAll()).thenReturn(List.of(r));

        var matches = controller.getMatches();
        assertThat(matches).isEmpty();
    }

    @Test
    void location_mismatch_excludes_donation() {
        Donation d = new Donation();
        d.setId(3L);
        d.setName("Carrot");
        d.setLocation("North");
        d.setExpiry(LocalDate.now().plusDays(5));

        Request r = new Request();
        r.setName("Carrot");
        r.setLocation("South"); // different

        when(donationRepository.findAll()).thenReturn(List.of(d));
        when(requestRepository.findAll()).thenReturn(List.of(r));

        var matches = controller.getMatches();
        assertThat(matches).isEmpty();
    }

    @Test
    void duplicate_requests_dont_duplicate_donations_in_results() {
        Donation d = new Donation();
        d.setId(4L);
        d.setName("Egg");
        d.setLocation("Lab");
        d.setExpiry(LocalDate.now().plusDays(2));

        Request r1 = new Request();
        r1.setName("Egg");
        r1.setLocation("Lab");

        Request r2 = new Request();
        r2.setName("Egg");
        r2.setLocation("Lab");

        when(donationRepository.findAll()).thenReturn(List.of(d));
        when(requestRepository.findAll()).thenReturn(List.of(r1, r2));

        var matches = controller.getMatches();
        assertThat(matches).hasSize(1);
    }
}
