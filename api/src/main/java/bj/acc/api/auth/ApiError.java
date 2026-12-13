package bj.acc.api.auth;

record ApiError(String code, String message) {
    static final ApiError INVALID = new ApiError("AUTH_INVALID", "Identifiants incorrects.");
    static final ApiError REQUIRED = new ApiError("AUTH_REQUIRED", "Connectez-vous pour continuer.");
    static final ApiError CLIENT_REQUIRED = new ApiError("AUTH_CLIENT_REQUIRED", "Requête de connexion non autorisée.");
    static final ApiError INVALID_REQUEST = new ApiError("AUTH_INVALID_REQUEST", "Vérifiez votre e-mail et votre mot de passe.");
}
