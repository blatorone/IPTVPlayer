package com.iptvplayer.shared.ui

import com.iptvplayer.shared.data.*
import com.iptvplayer.shared.resources.*


enum class VodCategory(val label: org.jetbrains.compose.resources.StringResource, terms: String) {
    ALL(Res.string.all_titles, ""),
    RECENT(Res.string.vod_category_recent, "neu|new|recent|latest|premieren"),
    THIS_YEAR(Res.string.vod_category_this_year, ""),
    POPULAR(Res.string.vod_category_popular, "beliebt|popular|trending|top[ -]?(?:filme|movies|serien|series|rated)"),
    CINEMA(Res.string.vod_category_cinema, "kino|kinofilme|cinema|theatrical"),
    CINEMA_THIS_YEAR(Res.string.vod_category_cinema_year, ""),
    CINEMA_LAST_YEAR(Res.string.vod_category_cinema_year, ""),
    NETFLIX(Res.string.vod_category_netflix, "netflix"),
    PRIME(Res.string.vod_category_prime, "prime(?:[ -]?video)?|amazon[ -]?prime"),
    APPLE(Res.string.vod_category_apple, "apple(?:[ -]?tv\\+?|[ -]?originals)?"),
    DISNEY(Res.string.vod_category_disney, "disney(?:[ -]?plus|\\+)?"),
    MAX(Res.string.vod_category_max, "hbo(?:[ -]?max)?|warner[ -]?max"),
    PARAMOUNT(Res.string.vod_category_paramount, "paramount(?:[ -]?plus|\\+)?"),
    SKY(Res.string.live_category_sky, "sky|wow"),
    PEACOCK(Res.string.vod_category_peacock, "peacock"),
    FAMILY(Res.string.vod_category_family, "kinder|kids|familie|family|familienfilme"),
    ANIMATION(Res.string.vod_category_animation, "animation|anime|cartoons?|zeichentrick"),
    ACTION(Res.string.vod_category_action, "action|adventure|abenteuer|martial arts"),
    COMEDY(Res.string.vod_category_comedy, "comedy|kom[oö]die[n]?|humor|sitcom"),
    HORROR(Res.string.vod_category_horror, "horror|grusel"),
    CRIME(Res.string.vod_category_crime, "crime|krimi|kriminal|thriller|mystery"),
    FANTASY(Res.string.vod_category_fantasy, "sci[ -]?fi|science fiction|fantasy|superhelden"),
    DOCUMENTARY(Res.string.live_category_documentary, "documentary|documentaries|dokus?|wissen"),
    ROMANCE(Res.string.vod_category_romance, "romance|romantik|liebe"),
    DRAMA(Res.string.vod_category_drama, "drama|dramen"),
    OTHER(Res.string.vod_category_other, "");

    val id: String get() = "vod:$name"
    val matcher = Regex("(?:^|[^\\p{L}\\p{N}])(?:$terms)(?=$|[^\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
    val derived: Boolean get() = this in setOf(ALL, THIS_YEAR, CINEMA_THIS_YEAR, CINEMA_LAST_YEAR, OTHER)
    val service: Boolean get() = this in NETFLIX..PEACOCK
}

fun vodCategory(group: PortalGroup): VodCategory =
    serviceCategory(group.name) ?: VodCategory.entries.firstOrNull {
        !it.derived && !it.service && it.matcher.containsMatchIn(group.name)
    } ?: VodCategory.OTHER

fun serviceCategory(label: String): VodCategory? =
    VodCategory.entries.firstOrNull { it.service && it.matcher.containsMatchIn(label) }
