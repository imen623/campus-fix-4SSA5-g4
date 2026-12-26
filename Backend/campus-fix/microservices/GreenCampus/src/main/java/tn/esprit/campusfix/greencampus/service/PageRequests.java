package tn.esprit.campusfix.greencampus.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.exception.ApiException;

final class PageRequests {
    private PageRequests() {
    }

    static Pageable create(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La page doit etre positive ou nulle et la taille comprise entre 1 et 100");
        }
        return PageRequest.of(page, size, sort);
    }
}
