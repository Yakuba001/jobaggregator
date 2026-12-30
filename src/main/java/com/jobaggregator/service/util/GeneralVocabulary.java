package com.jobaggregator.service.util;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.model.JobOffer;

import java.util.List;

public class GeneralVocabulary {

    private static final java.util.Map<String, List<String>> LOCATION_ALIASES = java.util.Map.of(
            "remote", List.of("remote", "віддалено", "удаленно", "удалённо", "worldwide", "anywhere"),
            "ukraine", List.of(
                    "ukraine", "україна", "украина",
                    "київ", "киев", "kyiv", "kiev",
                    "львів", "львов", "lviv",
                    "харків", "харьков", "kharkiv",
                    "дніпро", "днепр", "dnipro",
                    "одеса", "одесса", "odesa", "odessa",
                    "запоріжжя", "запорожье", "zaporizhzhia",
                    "вінниця", "винница", "vinnytsia",
                    "івано-франківськ", "ивано-франковск", "ivano-frankivsk",
                    "тернопіль", "тернополь", "ternopil",
                    "черкаси", "черкассы", "cherkasy",
                    "полтава", "poltava",
                    "хмельницький", "хмельницкий", "khmelnytskyi",
                    "чернівці", "черновцы", "chernivtsi",
                    "рівне", "ровно", "rivne",
                    "луцьк", "луцк", "lutsk",
                    "ужгород", "uzhhorod",
                    "житомир", "zhytomyr",
                    "суми", "суммы", "sumy",
                    "чернігів", "чернигов", "chernihiv",
                    "миколаїв", "николаев", "mykolaiv",
                    "кропивницький", "кропивницкий", "kropyvnytskyi"));

    private GeneralVocabulary() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static boolean matchesLocation(SearchQuery query, JobOffer offer) {
        if (query.location() == null || query.location().isBlank()) {
            return true;
        }
        if (offer == null || offer.location() == null || offer.location().isBlank()) {
            return false;
        }
        String offerLocLower = offer.location().toLowerCase();
        String searchLocLower = query.location().trim().toLowerCase();
        List<String> targets = LOCATION_ALIASES.getOrDefault(searchLocLower, List.of(searchLocLower));
        return targets.stream().anyMatch(offerLocLower::contains);
    }
}
