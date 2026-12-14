package bj.acc.api.prospects;

final class ProspectContacts {
    private ProspectContacts() {}

    static String phone(String value) {
        String compact = value.replaceAll("[ .()\\-]", "");
        if (compact.matches("01[0-9]{8}")) return "+229" + compact;
        if (compact.matches("0022901[0-9]{8}")) return "+" + compact.substring(2);
        if (compact.matches("\\+22901[0-9]{8}")) return compact;
        throw ProspectProblem.invalid("Saisissez un numéro béninois à dix chiffres commençant par 01.");
    }
}
