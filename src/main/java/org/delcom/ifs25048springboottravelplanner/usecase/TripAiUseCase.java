package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.domain.entity.AiGeneratedTrip;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.ITripAiService;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import java.util.Objects;

/** Creates a validated preview only. Persistence belongs to TripUseCase. */
public final class TripAiUseCase {
    public static final int MAX_PROMPT_LENGTH = 2000;
    private final ITripAiService ai;
    private final IUserRepository users;

    public TripAiUseCase(ITripAiService ai, IUserRepository users) {
        this.ai = Objects.requireNonNull(ai);
        this.users = Objects.requireNonNull(users);
    }

    public AiGeneratedTrip generate(Long actorId, String prompt) throws DomainException {
        UserUseCase.requireUser(users, actorId);
        if (prompt == null || prompt.isBlank() || prompt.length() > MAX_PROMPT_LENGTH) {
            throw new ValidationException("Travel prompt must contain 1–2000 characters.");
        }
        final AiGeneratedTrip draft;
        try {
            draft = ai.generateTrip(prompt.trim());
        } catch (DomainException | RuntimeException e) {
            throw new AiGenerationException("Unable to generate travel plan. Please retry or enter it manually.", e);
        }
        try {
            TripValidation.validate(draft);
        } catch (ValidationException e) {
            throw new AiGenerationException("AI returned an invalid travel plan. Please revise your prompt or enter it manually.", e);
        }
        return draft;
    }
}
