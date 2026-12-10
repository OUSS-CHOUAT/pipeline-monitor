package fr.pipelinemonitor.api.web;

/** Levée quand une ressource demandée n'existe pas : transformée en réponse HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
