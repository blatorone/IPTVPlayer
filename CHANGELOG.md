# Änderungen

## 2.0.8

- Live-TV: Sender mit unterschiedlicher Schreibweise werden zusammengeführt – Leerzeichen, Punkte und Bindestriche zählen nicht mehr („Sat.1“ = „SAT 1 HD“, „n-tv“ = „ntv“, „Sport 1“ = „Sport1“), Zahlwörter werden zu Ziffern („Kabel eins“ = „Kabel 1“, „RTL II“ = „RTL 2“), „&“/„und“/„and“ und ein „Fernsehen“ am Ende werden ignoriert. Dazu bekannte Namen: ProSieben = Pro7, Das Erste = ARD, Nickelodeon = Nick, National Geographic = Nat Geo, Eurosport = Eurosport 1.
- Live-TV: Sender, deren Name mit der Portal-Kategorie beginnt („DAZN 1“ in „DAZN“, „Sport 1“ in „Sport“), wurden auf „1“ gekürzt und alle zu einem Sender zusammengelegt (DAZN 1, Sport 1, Sky Premium Horror 1 …, unter „Sport“). Der Name bleibt jetzt ganz; DAZN kommt wieder unter „DAZN“.
- Länder werden in Kategorien auch erkannt, wenn der Ländername irgendwo steht („Germany VIP“, „Germany HEVC“, „24/7 Germany“, „Deutschland Sport“), und im Sendernamen auch mit Kürzel hinten („ProSieben DE“, „ProSieben - DE“) – solche Sender werden mit den gleichen der anderen Quellen zusammengeführt.
- Quellen laden schneller, wenn ein Portal gar nicht antwortet: Die App gibt es dann sofort auf und geht zum nächsten, statt nacheinander weitere Adressen und Ladewege mit je eigener Wartezeit zu probieren (beim Start und bei „Alle Quellen aktualisieren“).
- Qualitätsangaben im Sendernamen trennen keine Sender mehr – auch mitten im Namen und neu 2K, QHD, 1440p, 50fps, HQ: „ProSieben FHD“, „Pro7 2K“, „ProSieben QHD 50fps“ gehören zu ProSieben. Ausnahme „Ultra“: Ein Sender mit „Ultra“ im Namen (z. B. „Sky Sport Ultra HD“) bleibt ein eigener Sender.
- DAZN: „DAZN 1 Bar“ gehört zu DAZN 1 (ebenso 2 usw.); „DAZN 1 Event“ und „DAZN Event 1“ sind ein eigener Sender.
- Ein Sender eines neuen Portals ohne Länderkennung wird dem gleichen Sender der anderen Quellen zugeordnet, auch bei anderer Schreibweise.
- Eigene Sender und Zuordnungen aus „Zusammengeführte Quellen“ gingen nach einem Neustart verloren, wenn ein Portal seine Sender-Links bei jedem Laden ändert. Sie werden jetzt über die feste Sendernummer der Quelle gespeichert; bisherige Einstellungen werden übernommen.
- Filme und Serien: Gleiche Titel in anderer Schreibweise werden zusammengeführt („Spider-Man: No Way Home“ = „Spider Man - No Way Home“, „Fast & Furious“ = „Fast and Furious“); das Jahr muss weiterhin passen.

## 2.0.7

- Neue Kategorie „Krimi“ bei Live-TV (Sky Krimi, Sky Crime, 13th Street, RTL Crime, Crime + Investigation, „Polisiye“ …).
- Kategorien bei Live-TV werden besser erkannt, auch in anderen Sprachen (Türkisch, Englisch, Französisch, Italienisch, Spanisch, Polnisch, Niederländisch, Portugiesisch – z. B. „Spor“, „Haber“, „Çocuk“, „Infos“, „Notizie“) und an bekannten Sendern ohne passendes Wort im Namen (n-tv, Welt, Kika, Nickelodeon, MTV, Bibel TV, Discovery, Sport1, Eurosport …).
- „Alle Sender zeigen“: „Mehrere auswählen“ – Sender abhaken (✓) und mit „Ausgewählte zuordnen“ gemeinsam einem Sender zuordnen oder zusammen als neuen eigenen Sender anlegen.
- Eigener Sender: Beim Anlegen (in der bisherigen, einer anderen oder einer neuen Kategorie) wird nach dem Namen gefragt – vorausgefüllt, frei änderbar.
- Sendernamen mit ausgeschriebenem Land davor („Germany: ProSieben“, „DEUTSCHLAND - ZDF“) werden jetzt wie „DE: ProSieben“ erkannt und mit den gleichen Sendern zusammengeführt (vorher blieb das Land im Namen stehen).
- Serien: Wird eine Folge als gesehen markiert und davor (auch in früheren Staffeln) sind noch ungesehene Folgen, fragt die App „Nur diese Folge“ oder „Auch alle davor“. Als ungesehen markieren bleibt ohne Rückfrage bei der einzelnen Folge.
- Zurück in der Suche führt zur zuletzt geöffneten Seite (Live-TV, Filme oder Serien) statt ins alte Seitenmenü.
- Update-Fenster: Der Fokus steht auf „Herunterladen“, links ist „Abbrechen“. Mit Hoch geht es in den Changelog, der sich mit Hoch/Runter lesen lässt; am Ende führt Runter zurück auf „Herunterladen“.
- „Zusammengeführte Quellen“ → „Alle Sender zeigen“: alle Sender der gewählten Länder so, wie sie in der Quelle heißen, nach Quelle geordnet; in Grün dahinter, wo sie gerade eingeordnet sind (Kategorie: Sender). Die Suche filtert. Einen Sender wählen öffnet dieselben Möglichkeiten wie beim Zuordnen.
- Zuordnen eines Eintrags: neu „In neue Kategorie (als eigener Sender)“ – Name eingeben, die Kategorie wird angelegt und der Eintrag kommt als eigener Sender hinein.
- Handy-Seite: Die MAC-Adresse steht in einer Zeile (Präfix aus der Liste oder eigener, dann die Gerätestellen); die Doppelpunkte kommen beim Tippen von selbst. Die Startauswahl nach dem QR-Code ist neu gestaltet, und vor dem Verbinden nutzt die Seite die Farben der App. Beispiele in den Feldern verschwinden beim Antippen.

## 2.0.6

- „Zusammengeführte Quellen“ → „In eine andere Kategorie verschieben“: Über der Senderliste der gewählten Kategorie steht „Als eigenen Sender in diese Kategorie“ – der Eintrag wird abgetrennt und kommt als eigener Sender dorthin (nach Rückfrage).
- „Zusammengeführte Quellen“ Schritt für Schritt: Kategorie (mit Senderzahl) → Sender (die Suche springt zum Sender, sie filtert nicht) → Einträge des Senders (Portal, Originalname, Land) → „In dieser Kategorie einem Sender zuordnen“, „In eine andere Kategorie verschieben“ (Kategorie, dann Sender wählen), „Als eigenen Sender führen“ oder „Automatische Zuordnung wiederherstellen“. Vor dem Verschieben wird gefragt. Der Fokus steht nie zuerst auf der Suche, sondern auf dem ersten bzw. zuletzt gewählten Eintrag.
- „Zusammengeführte Quellen“: Ein Sender zeigt seine Einträge (Quelle · Name dort · Land). Ein falsch zugeordneter Eintrag lässt sich einem anderen Sender zuordnen (mit Suchfeld), als eigener Sender führen oder wieder automatisch zuordnen lassen; das bleibt nach dem Neuladen.
- „Zusammengeführte Quellen“: Der Fokus steht auf der zuletzt geöffneten Kategorie bzw. dem zuletzt geöffneten Sender (vorher auf „Zurück“), sonst auf dem ersten Eintrag.
- Filme und Serien: Beim ersten Öffnen nach dem Start kommt „Mein Bereich“, wenn dort etwas ist, sonst die erste Kategorie. Danach wird bis zum Schließen der App die zuletzt geöffnete Kategorie gemerkt.
- Kategorien bei Live-TV verschieben läuft flüssiger: Die Senderliste wird erst nach dem Verschieben neu geordnet, gespeichert wird, sobald die Schritte pausieren.
- Quellen → „Zusammengeführte Quellen“ öffnete keine Seite (sie erschien nur über Einstellungen). Jetzt öffnet sie sich direkt; Zurück führt wieder zu den Quellen.
- Trakt verbinden: Der Fokus springt nicht mehr nach oben, wenn das Verbinden von selbst startet (z. B. nach dem Eintragen der API per Handy). Er geht auf den QR-Code, nach dem Verbinden auf „Jetzt synchronisieren“.
- Merkliste: Serien, die mehrfach gespeichert waren (z. B. von Trakt und vom Portal), ließen sich nicht entfernen – es kam „hinzugefügt“. Jetzt wird jeder Eintrag der Serie entfernt.
- Kategorien verschieben: Die Liste läuft mit, die verschobene Kategorie bleibt sichtbar – wie beim Verschieben von Sendern.
- Handy-Seite: „Quelle hinzufügen“ zeigt je nach Art die passenden Felder wie in der App – Stalker mit http:// oder https:// und Server (oder eigener Adresse), MAC-Präfix aus der Liste (oder eigenem) plus Gerätestellen mit Vorschau der MAC-Adresse und optional Benutzername, Passwort, Seriennummer, Device ID und Device ID 2; Xtream mit Server, Benutzername und Passwort; M3U mit dem Link der Liste. Für alle: Programm (EPG) von der Quelle oder extern und eigener User-Agent.
- Quellen: Der Knopf heißt jetzt „Quelle hinzufügen (Stalker, Xtream, M3U)“ (vorher „Stalker-Portal hinzufügen“, obwohl dahinter schon die Wahl der Art kam). Im Dialog steht neben „Stalker-Portal · Xtream · M3U“ jetzt „Per Handy einrichten“ – öffnet wie gewohnt den QR-Code; auf dem Handy lassen sich alle drei Arten bequem eintippen.
- Pro Quelle: „Programm (EPG) dieser Quelle“ – von der Quelle selbst oder extern mit einer eigenen XMLTV-Adresse; die Sender dieser Quelle nehmen dann ihr Programm von dort, alle anderen weiter vom Portal. Dazu ein eigener User-Agent pro Quelle (optional).
- Einstellungen → Wiedergabe: „User-Agent für alle Quellen (optional)“. Er gilt für Senderliste, Programm und Wiedergabe; eine Quelle mit eigenem User-Agent nutzt ihren. Leer bleibt alles wie bisher.
- M3U: Filme und Serien in einer Wiedergabeliste (Links mit /movie/ und /series/ oder Videodateien) erscheinen bei Filme und Serien statt als Sender; die Folgen einer Serie („S01E02“) werden zu Staffeln zusammengefasst.
- Handy-Seite: „Quelle hinzufügen“ mit Stalker-Portal, Xtream oder M3U – jeweils nur mit den passenden Feldern; ein Link mit Benutzername und Passwort darin wird erkannt und aufgeteilt. Die Quellenliste dort zeigt die Art jeder Quelle.
- M3U: Nennt eine Wiedergabeliste ihre Programmquelle (url-tvg), wird sie automatisch zu den EPG-Quellen hinzugefügt. Die Liste wird pro Aktualisierung nur noch einmal geladen.
- Einstellungen → Wiedergabe: „Quelle beim Senderwechsel anzeigen (oben rechts)“ – die Anzeige der Quelle beim Umschalten lässt sich ausschalten (standardmäßig an).
- Xtream bearbeiten: Benutzername und Passwort der gespeicherten Quelle sind vorausgefüllt.
- Neue Quellen neben den Stalker-Portalen: **Xtream** (Server-Adresse, Benutzername, Passwort – mit Live-TV, Filmen, Serien und Programm) und **M3U** (Adresse einer Wiedergabeliste oder eine lokale Liste vom Gerät). Beim Hinzufügen wählst du zuerst die Art; ein Link, in dem Benutzername und Passwort stecken (…/get.php?username=…), wird erkannt, aufgeteilt und kann als Xtream eingebunden werden. Die neuen Quellen werden wie die Portale zusammengeführt, kategorisiert und beim Wechsel genutzt; „Quellen zusammenführen“ aus trennt sie wie gewohnt.
- Die Quellenliste, die Quellen-Auswahl im Vollbild und die Quellen-Anzeige nennen die Art („Quelle 1 · anbieter.tv (Xtream)“) – nur wenn verschiedene Arten da sind; mit nur Stalker-Portalen bleibt alles wie bisher. (In Beta 2 stand fälschlich „()“ hinter den Namen.) Auf der Handy-Seite heißt der Bereich „Quellen“.
- Portal hinzufügen/bearbeiten: „Weitere Zugangsdaten (optional)“ – Benutzername, Passwort, Seriennummer, Device ID und Device ID 2, für Anbieter, die sie verlangen. Nur ausgefüllte Felder werden gesendet; alles wird verschlüsselt gespeichert.
- Start beim Einschalten/Aufwecken: Wird einer der beiden Schalter eingeschaltet und fehlt die Berechtigung „Über anderen Apps einblenden“, öffnet sich die Systemseite sofort (dort einmal „Erlauben“ – Android lässt keine App sie selbst setzen; sie bleibt über alle Updates). Geräte bis Android 9 (z. B. Fire OS 7) brauchen sie gar nicht mehr. Fire TV mit Fire OS 8 (keine Einstellungsseite dafür): StreamWatch erteilt sie sich selbst über „ADB-Debugging“ des Geräts – ohne Computer, mit Anleitung in den Einstellungen. Nach jedem Update von StreamWatch hielt Android den Wächter fürs Aufwecken an, bis die App einmal geöffnet wurde – nach einem Update startete StreamWatch beim Aufwecken also nicht. Jetzt läuft er nach einem Update von selbst wieder an.
- Einstellungen → Quellen → „Zusammengeführte Quellen“ (bei zusammengeführten Quellen): alle Kategorien mit ihren Sendern. OK auf einen Sender zeigt, aus welchen Portalen er stammt – mit dem Namen dort und dem Länderkürzel. Lange drücken verschiebt ihn: Kategorie wählen, dann den Sender, vor den er soll (oder „Ans Ende“), bestätigen – die Zuordnung bleibt auch nach dem Neuladen.
- Programmführer: Im Menü eines Senders (OK lange drücken) gibt es „Umbenennen“ und „In Kategorie verschieben“ – auch in eine neue Kategorie („Neue Kategorie erstellen und einfügen“). Im Menü einer Kategorie „Umbenennen“ und „Neue Kategorie erstellen“; eine leere eigene Kategorie zeigt „+ Sender hinzufügen“.
- Filme und Serien: Kategorien lassen sich jetzt auch umbenennen (OK lange auf die Kategorie).
- Live-TV-Favoriten: Im Sender-Menü „Zu Favoriten hinzufügen“ – die Kategorie „Favoriten“ entsteht dabei (ganz oben), der Sender wird nur kopiert und bleibt in seiner Kategorie. In den Favoriten lässt er sich verschieben und mit „Aus Favoriten entfernen“ wieder herausnehmen. Beim Erstellen einer Kategorie wird auch „Favoriten erstellen“ angeboten, solange es keine gibt.
- „Zusammengeführte Quellen“: Zurück geht Schritt für Schritt (Herkunft → Sender → Kategorien → Quellen).
- Kategorie-Menü (Live-TV): „Kategorie löschen“ – für eigene Kategorien, die Favoriten und Kategorien ohne Sender, mit Rückfrage. Die Sender einer gelöschten eigenen Kategorie kommen zurück in ihre ursprüngliche Kategorie.
- Verschieben (Sender und Kategorien, auch bei Filmen und Serien): Die Pfeiltasten verschieben jetzt immer, egal wo der Fokus gerade ist – vorher ging das nur einmal, danach musste die Kategorie neu geöffnet werden. Gedrückt halten verschiebt schnell und flüssig weiter, OK oder Zurück beendet das Verschieben.

## 2.0.5

- Filme und Serien: Die Poster fehlten wieder, solange TMDB, Trakt oder TVmaze noch suchten (und die Suchen warteten aufeinander). Jetzt zeigt jede Karte sofort ein Bild – erst das des Portals, und sobald TMDB, dann Trakt, dann TVmaze eins gefunden haben, deren. Jeder Dienst hat seine eigene Warteschlange, so geht es deutlich schneller. Die Bilder der Folgen bleiben, wie sie sind.

## 2.0.4

- Filme und Serien: Der StreamWatch-Rahmen und die Kategorien stehen wieder an ihrem gewohnten Platz. Der Ladebalken (Start, Portale, Trakt) nimmt keinen eigenen Platz mehr ein, sondern läuft als dünner Streifen im Rand über dem Rahmen; Kategoriename und Poster rücken dadurch nach oben.
- Mein Bereich: Ein von dort geöffneter Film zeigt auf seiner Seite jetzt richtig „auf der Merkliste“ (vorher wirkte er nicht markiert), und Entfernen dort trifft auch den gespeicherten Eintrag.
- Mein Bereich: Zurück von einem geöffneten Film oder einer Serie führt wieder auf die Karte, von der aus er geöffnet wurde – Schritt für Schritt, statt zu einer Kategorie oder nach ganz oben zu springen.
- Filme und Serien: Weitere Titel einer Kategorie laden jetzt von selbst, wenn du ans Ende der Reihe kommst (der Knopf „Weitere Titel laden“ ist weg). Ein Pfeil nach dem letzten Titel zeigt, dass noch welche kommen; gibt es keine mehr, ist er weg.
- Filme und Serien aufgeräumt und höher: Der Ladebalken für Start, Portale und Trakt sitzt fest über dem StreamWatch-Rahmen; darunter Menü, Kategorien und direkt darunter der Kategoriename mit der Titelanzahl (keine eigene Zeile mehr). Der Balken beim Laden einer Kategorie bleibt über den Postern, ebenfalls an festem Platz. Die Abstände sind kleiner – die Posterreihen mit ihren Titeln sind ganz zu sehen, und nichts verschiebt sich.
- Poster überall (alle Kategorien, Mein Bereich, Detailseiten, Suche): zuerst TMDB, dann Trakt, dann TVmaze (Serien), das Portal-Poster nur noch als Letztes. Gefundene Poster werden gemerkt; Trakt und TVmaze werden dabei so gebremst, dass ihre Anfragegrenzen nicht erreicht werden.
- Trakt: Statt der Zwei-Minuten-Regel merkt sich die App, welche Merklisten-Änderungen auf diesem Gerät noch zu Trakt unterwegs sind oder nach dem Laden der Trakt-Liste gemacht wurden – diese bleiben beim Abgleich so, wie du sie gesetzt hast. Hinzufügen und gleich wieder entfernen wird so richtig übertragen.
- Trakt im Hintergrund (Kategoriewechsel, jede Minute, Rückkehr in die App) läuft jetzt still – ohne Ladebalken und ohne Meldung. Balken und „Synchronisierung abgeschlossen“ kommen nur beim Start, nach eigenen Änderungen (hinzufügen, entfernen, gesehen …) und beim Synchronisieren von Hand.
- Mein Bereich: Poster kommen zuerst von TMDB, dann Trakt, dann TVmaze (Serien) und erst zuletzt vom Portal. Gefundene Poster werden gemerkt. Vorher wurde zuerst in den Portalen gesucht, und ein langsames Portal ließ das Poster leer.
- Mein Bereich: Nach dem Entfernen von der Merkliste bleibt der Fokus in der Reihe – auf dem Titel, der jetzt an der Stelle steht (beim letzten auf dem davor), statt hoch zur Kategorie zu springen.
- Trakt: Was auf einem anderen Gerät oder bei Trakt von der Merkliste genommen wird, verschwindet jetzt auch hier (vorher fügte der Abgleich nur hinzu). Titel, die gerade erst hinzugefügt wurden, bleiben dabei stehen.
- Filme und Serien: Die Statuszeile mit dem Ladebalken hat jetzt immer ihren festen Platz – beim Aktualisieren (z. B. Trakt) erscheint nur der Balken, nichts rutscht mehr nach unten.
- Mein Bereich: Kommt beim Aktualisieren vorne ein Titel dazu, bleibt der Fokus auf dem Titel, auf dem er war; die Reihe erweitert sich nach links.
- Mein Bereich: Von jedem Poster der Merkliste führt Hoch direkt zum Knopf „Sortierung“ (vorher erst ganz nach rechts gehen).
- Trakt: Die Merkliste der App ist wieder die Trakt-Merkliste (Watchlist), nicht mehr die Favoriten. Beim ersten Abgleich wird einmal alles neu geladen und die Merkliste der App zu Trakt übertragen.
- Mein Bereich: Die Merkliste zeigt zuletzt hinzugefügte Titel zuerst (Datum von Trakt). Daneben „Sortierung“: Zuletzt hinzugefügt, Name oder Erscheinungsjahr – getrennt nach Filmen und Serien wie bisher.
- Mein Bereich: Titel standen manchmal doppelt in der Merkliste und bei „Zuletzt gesehen“ (derselbe Titel einmal mit, einmal ohne Portal-Treffer gespeichert). Jetzt gibt es jeden Titel einmal; Entfernen nimmt auch die Kopie mit. Ein gespeicherter Wiedergabepunkt bleibt erhalten.
- Tastentöne kamen doppelt (die neue Compose-Version spielt sie zusätzlich selbst). Jetzt erklingt jeder Ton einmal und folgt wieder der Einstellung „Tastentöne“.
- Trakt wie bei einem Streamingdienst: Kommt StreamWatch in den Vordergrund, wird sofort abgeglichen, und solange Filme oder Serien offen sind, jede Minute. Was du auf einem anderen Gerät oder direkt bei Trakt setzt (Merkliste, gesehen, Wiedergabepunkt), ist so nach kurzer Zeit auch hier. Gibt es nichts Neues, ist das nur eine kleine Anfrage.
- Merkliste: Titel werden über ihre Kennungen (Trakt, TMDB, IMDb) erkannt, nicht über eine Suche in den Portalen. „Mein Bereich“ zeigt jetzt die ganze Merkliste – auch Titel, die gerade kein Portal hat, mit Poster von TMDB. Erst beim Öffnen wird so ein Titel in den Portalen gesucht.
- Filme und Serien: Die Bewertung (z. B. von Trakt) zeigte bei jedem Titel „%2$.1f / 10“ statt der Zahl. Jetzt steht dort z. B. „Trakt-Bewertung: 7,5 / 10“.
- Eingabefelder (Suche, EPG-Name, Portaladresse, Passwörter …): Mit der Fernbedienung landet der Fokus zuerst auf dem Feld, ohne dass die Tastatur aufgeht – OK öffnet sie. „Fertig“ oder „Weiter“ schließt sie und springt zum nächsten Feld, ohne es zu öffnen. Die Suche startet so wieder im Suchfeld. Neu unter Bedienung: „Tastatur automatisch öffnen“ (Standard aus) – an, öffnet sich die Tastatur sofort, und Seiten setzen den Fokus zuerst auf den Knopf unter (oder über) dem Feld.
- Sender-Menü → EPG-Name → „Aus der Quelle wählen“: Der Fokus steht zuerst auf dem ersten gefundenen Programm, nicht in der Tastatur.
- Filme und Serien: Von „Beliebt“ nach oben landet der Fokus wieder auf dem Titel, auf dem er vorher war. Zurück fragt jetzt, ob die App geschlossen werden soll (wie bei Live-TV), statt zu Live-TV zu springen.
- Mein Bereich: OK lange drücken öffnet auch hier das Menü – Titel lassen sich so von der Merkliste entfernen (oder hinzufügen). Das Lesezeichen oben rechts stimmt jetzt auch hier.
- Filme, Serien und Mein Bereich: Jeder Kategoriewechsel gleicht einmal mit Trakt ab (mit Trakt-Konto) – so ist immer der aktuelle Stand da. Gibt es auf Trakt nichts Neues, geht das in einem Augenblick.
- Live-TV im Vollbild: Auch die Kategorien- und die Menüliste zeigen „Zurück“ nur noch, wenn die Zurück-Schaltfläche eingeschaltet ist.

- Trakt: Nach einer Änderung an der Merkliste blieb der Abgleich lange bei „Lade Merkliste: Seite 1 von 1“ stehen – jeder Favorit, der nicht in den geladenen Katalogen stand, wurde bei jedem Abgleich in allen Portalen gesucht. Jetzt werden die Favoriten wie der Gesehen-Status von Filmen und Serien nur mit den geladenen Katalogen abgeglichen und der Abgleich ist nach Sekunden fertig. Start und Dauer des Abgleichs stehen im Diagnosebericht.
- Live-TV: Startet StreamWatch, während das Gerät noch aufwacht (oder nach einem Abstecher zum Home-Bildschirm), läuft der Sender jetzt von selbst weiter – vorher blieb er pausiert bei 00:00, bis man OK drückte. Ohne Timeshift geht es an der Live-Stelle weiter, mit Timeshift dort, wo pausiert wurde.
- Trakt: Die Merkliste wird nicht mehr bei jeder Änderung komplett übertragen (jede Änderung geht ja schon einzeln sofort raus), nur noch beim ersten Abgleich oder nach einer fehlgeschlagenen Übertragung. Danach zeigt der Abgleich „Prüfe, ob neue Trakt-Daten vorliegen …“ statt bei „Übertrage Merkliste“ stehen zu bleiben.
- Bedienung: Neue Funktion „Intelligenten Wechsel ein/aus“ für jede Taste (auch gelernte). Beim Drücken erscheint „Intelligenter Wechsel an“ bzw. „aus“, auch im Vollbild.
- Trakt: Die Merkliste der App wird jetzt mit den Trakt-**Favoriten** abgeglichen (vorher mit der Trakt-Watchlist) – getrennt nach Filmen und Serien. Beim ersten Abgleich wird alles neu geladen und die Merkliste der App zu den Favoriten übertragen.
- Trakt: Von der Merkliste entfernte Titel werden jetzt auch auf Trakt entfernt (vorher kamen sie beim nächsten Abgleich zurück). Änderungen an der Liste auf Trakt werden auch ohne kompletten Abgleich erkannt.
- Trakt: Merkliste hinzufügen/entfernen, „gesehen“/„ungesehen“ markieren und Stopp (Filme und Serien) gleichen jetzt sofort mit Trakt ab – kurz danach erscheint wie gewohnt „Trakt-Synchronisierung abgeschlossen“.
- Serien: Jede Folge ist jetzt eine Kachel – Bild, Titel, Beschreibung und Fortschritt gehören sichtbar zusammen. Nicht angefangene Folgen startest du mit OK auf die Kachel; bei angefangenen gibt es „Fortsetzen“ und „Von vorne“. Die Größen bleiben wie bisher.
- Merkliste: Auch auf der Detailseite eines Titels steht das Lesezeichen oben rechts auf dem Poster.
- Titel-Menü (OK lange auf einen Film oder eine Serie): Das Loslassen der langen Taste fügte den Titel sofort zur Merkliste hinzu bzw. entfernte ihn. Jetzt öffnet sich nur das Menü; erst ein neuer Druck auf OK wählt aus.
- Bedienung → Tasten belegen: Pfeiltasten, Wiedergabetaste, lange Zurück-Taste sowie Wischen und Tippen sind jetzt getrennt für „Live-TV im Vollbild“ und „Filme und Serien im Vollbild“ einstellbar. Neue Funktionen: „10 Sekunden zurück“ und „10 Sekunden vor“.
- „Taste lernen“: Eine beliebige Taste der Fernbedienung drücken (z. B. Rot, Info, Kanal +), dann wählen, wo sie wirkt (Live-TV oder Filme und Serien im Vollbild), ob kurz oder lang gedrückt, und welche Funktion sie hat. Gelernte Tasten stehen in der Liste und lassen sich entfernen. OK, Zurück, Pfeiltasten, Home, Lautstärke und die Wiedergabetaste werden nicht gelernt.
- Merkliste: Titel auf der Merkliste haben oben rechts ein kleines Lesezeichen in der App-Farbe – in den Listen und in „Mein Bereich“.
- Filme und Serien: Die beiden großen Vorschläge stehen jetzt unter den Titeln, mit der Überschrift „Beliebt“. Der Kategoriename steht nur noch einmal oben. Die Ladeleiste verschiebt die Titel nicht mehr nach unten. „Kategorien verwalten“ ist aus der Kategorienleiste entfernt – dafür OK lange auf eine Kategorie drücken (sind alle ausgeblendet, bleibt der Knopf).
- Serien: Von den Knöpfen (Fortsetzen, Abspielen …) führt Hoch zuerst zur Beschreibung zurück, erst der nächste Druck zu den Kategorien.
- Programmführer: Die Sendungsbeschreibung steht neben Sender/Uhrzeit, Sendung und Restzeit (mehr Platz, bis zu 8 Zeilen); alles andere bleibt an seinem Platz.
- Filme und Serien: OK lange drücken (oder lange tippen) auf einen Titel öffnet ein Menü mit „Zur Merkliste hinzufügen“ bzw. „Von der Merkliste entfernen“ und „Details öffnen“.
- Bedienung → Tasten belegen: neu „OK lange drücken auf einen Sender“ (Programmführer: Sender-Menü, EPG aktualisieren, Vormerken, Im Vollbild abspielen) und „OK lange drücken auf einen Titel“ (Filme und Serien: Menü, Merkliste, Details). Auch auf der Handy-Seite einstellbar.
- Intelligenter Wechsel: Die Pause nach drei Fehlversuchen gilt jetzt nur für den betroffenen Sender (bis zum Neustart der App oder 6 Stunden). Andere Sender behalten den intelligenten Wechsel.
- Nach einem automatischen Senderwechsel steht unter „Quelle: …“, wie gewechselt wurde: grün „Intelligenter Wechsel“ (an derselben Stelle weiter), rot „Hart gewechselt – intelligenter Wechsel ist an“, „Intelligenter Wechsel pausiert“ oder „Intelligenter Wechsel aus“.
- Sender-Menü (lange OK drücken): neuer Punkt „EPG aktualisieren“ – wie „Jetzt aktualisieren“ in den Einstellungen.
- Programm (EPG): „EPG beim Start aktualisieren“ lädt das Programm jetzt wirklich neu – vorher galt das gespeicherte Programm als frisch, solange es jünger als das eingestellte Intervall war, und es wurde nichts geholt. Nach der Rückkehr in die App wird sofort geprüft, ob das Programm älter als das Intervall ist (vorher erst bis zu 15 Minuten später). Und das Alter zählt ab dem Abruf beim Portal: Eine Zeile, die ein schon 5 Stunden altes Programm übernahm, galt sonst als neu und wurde erst ein ganzes Intervall später erneuert.
- Fließender Portalwechsel: Klappt er dreimal innerhalb von 15 Minuten nicht (Ersatzportal nicht bereit oder Abstand unbekannt), schaltet die App ihn ab und wechselt hart – bis zum nächsten Start der App oder für 6 Stunden. Die Einstellung zeigt dann, bis wann. Diagnose: „smooth_paused“.
- Loop- und Standbild-Erkennung: Ein Stream galt manchmal gleich nach dem Start als „zurückgespult“ (mit Timeshift), dann waren Loop- und Standbild-Erkennung für ihn aus. Jetzt zählt nur noch, wenn du selbst zurückspulst oder pausierst.
- Einstellungen: Der Hinweis zum fließenden Portalwechsel steht wieder direkt unter dem Schalter, darunter die Option „Zweites Portal dauerhaft mitlaufen lassen“.
- Fließender Portalwechsel: Ob das zweite Portal dauerhaft mitläuft, ist jetzt wählbar („Zweites Portal dauerhaft mitlaufen lassen“, Standard: aus). Aus: Es startet erst beim ersten Anzeichen einer Störung (Hängen, Standbild, beginnender Loop) und wird nach 30 s ohne Störung wieder beendet; der Abstand wird dann mit dem Ton von vor der Störung gemessen. Auch auf der Handy-Seite einstellbar.
- Fließender Portalwechsel (experimentell), neu aufgebaut: Das nächste Portal läuft jetzt dauerhaft im Hintergrund mit. Die App nimmt es auf und hört seinen Ton lautlos mit (ohne Lautsprecher) und misst alle 5 Sekunden, wie viele Sekunden es vor oder hinter dem laufenden Stream liegt. Bei Standbild, Hängen, Rücksprung oder Loop setzt der Wechsel genau dort an, wo du zuletzt etwas Neues gesehen hast – bei einem Loop am Beginn der Wiederholung. Wiederholt sich das Ersatzportal selbst, wird es verworfen und später neu versucht. Ohne gemessenen Abstand startet das nächste Portal an seiner Live-Kante (vorher sprang es nach einem Loop 13 s zurück und zeigte dadurch 20–35 s doppelt). Braucht dauerhaft doppelte Daten. Diagnose: „smooth_live_lag“, „smooth_standby … live“.
- Timeshift: Ein absichtlich versetzt gestarteter Stream (fließender Wechsel) galt bisher als „zurückgespult“, dann waren Loop- und Standbild-Erkennung für diesen Stream aus. Jetzt zählt nur noch eigenes Zurückspulen.
- Live-TV, Loops: Manche Portale wiederholen ein Stück des Senders, ohne dass die Wiedergabe zurückspringt – das wurde bisher nicht erkannt (teils 6 Wiederholungen ohne Wechsel). Die App vergleicht jetzt zusätzlich den Inhalt (Lautstärkeverlauf, bei durchgereichtem Dolby die Bildhelligkeit): Kommt ein Stück von mindestens 8 Sekunden wieder, wechselt sie nach etwa 15 Sekunden auf die nächste Quelle. Mit „Fließender Portalwechsel“ setzt ein Portal, das genug hinterherläuft, an der Stelle vor der Wiederholung fort. Die Diagnose vermerkt „playback_content_loop“.
- Live-TV: Beim Sender, der beim Start automatisch weiterläuft, stand in der Quellen-Auswahl nur das Portal. Jetzt steht dort wie sonst Portalnummer, Qualität und Portal (die Qualität ab dem zweiten Start).
- Umbau für die iOS-App: Portal-Anbindung, Senderlisten, Zusammenführung der Portale, Länder-Erkennung, Programm-Guide, Senderliste im Vollbild, Guide-Steuerung, Farben, Knöpfe und Einstellungszeilen liegen jetzt in einem gemeinsamen Teil, den StreamWatch für Android und iOS gleichermaßen nutzt. Bedienung und Aussehen bleiben unverändert; Einstellungen und gespeicherte Daten bleiben erhalten.

## 2.0.3

- Ton: DTS, DTS-HD (Kern), Dolby TrueHD und Dolby Digital (Plus) laufen jetzt auch auf Geräten ohne eigenen Decoder (z. B. Fire TV Stick). Dafür bringt die App einen eigenen FFmpeg-Tondecoder (LGPL) mit; die Decoder des Geräts und das Durchreichen an Fernseher oder Receiver haben weiterhin Vorrang. Kann ein Tonformat trotzdem nicht abgespielt werden, bricht der Film nicht mehr mit „über keine Quelle abspielbar“ ab: Das Bild läuft weiter, ein Hinweis nennt das Format, die Diagnose vermerkt es.
- EPG richtig zuordnen: Sender-Menü → „EPG-Name ändern“ → „Aus der Quelle wählen“. Beim Portal-Programm stehen dort alle EPG-Kennungen (xmltv_id) der Portal-Senderlisten – unabhängig vom Sendernamen, jede nur einmal, mit Suche und laufender Sendung. Die Auswahl lädt das Programm genau dieser Kennung (z. B. ProSieben MAXX statt ProSieben). Bei eigener XMLTV-Quelle stehen die Sender der Datei mit laufender Sendung zur Wahl.
- Bedienung: „Tasten belegen“ und „Touch“ (Wischen und Tippen) sind zwei eigene Punkte. Statt „Standard“ steht dort, was die Taste oder Geste wirklich tut (z. B. „Nach oben wischen: Nächster Sender“). Der Schalter für die Zurück-Schaltfläche steht unter „Touch“.
- Farben: 40 neue dreifarbige Verläufe, darunter „Beta iOS“ (blau → lila → pink, mit Apfel-Symbol) – er ist die neue Standardfarbe (wer schon eine Farbe gewählt hat, behält sie). Die Farbauswahl hat die Knöpfe „Farben“, „Farbverläufe zweifach“ und „Farbverläufe dreifach“, das Beispielbild bleibt immer sichtbar.

## 2.0.2

- Technik: Suche und Namensvergleich der Sender liegen jetzt in einem gemeinsamen Modul, das auch die kommende iOS-App nutzt. Für die Bedienung ändert sich nichts.
- Folgen und Filme: Bei angefangenen steht jetzt auch der Anteil, z. B. „Angefangen · 42 %“.
- Updates: Auch der Release-Kanal liest jetzt die Liste der Versionen und nimmt nur Android-Versionen (Tags v…). Vorbereitung für iOS-Versionen im selben Repository; ein nicht erreichbares Repository meldet „Update-Kanal nicht verfügbar“ statt „kein Update“.
- Fortschritt in Prozent: Der Knopf „Fortsetzen“ zeigt, wie viel vom Film bzw. der Folge gesehen ist (z. B. „Fortsetzen · 42 %“), ebenso die Zeile darüber und „Weiter schauen“. Bei Serien steht neben „Staffeln“, wie viel der ganzen Serie gesehen ist, und neben „Staffelstatus“, wie viel der Staffel.
- Trakt: Wer eine Folge nach 80 %, aber vor dem Abspann stoppte, bekam sie bei Trakt als gesehen markiert, obwohl die App den Fortschritt zum Weiterschauen speicherte. Vor dem Ende (Folge: Abspann, Film: 95 %) meldet die App Trakt jetzt eine Pause; Trakt behält dann den Fortschritt. Als gesehen zählt es erst am Ende oder beim Wechsel zur nächsten Folge.
- Serien: Kommt die Einblendung „Nächste Folge“ zu früh, bricht die Zurück-Taste sie ab. Die Folge läuft dann bis zum echten Ende weiter, danach geht es wie gewohnt weiter. Die zu früh erkannte Abspann-Stelle dieser Folge wird verworfen und beim nächsten Mal neu gemessen; die Diagnose vermerkt den Abbruch (nur Zeiten).
- Sichtbarkeit wird mit einem Auge gezeigt statt mit einem Schalter: offenes Auge = eingeblendet, durchgestrichenes Auge = ausgeblendet – am Fernseher in den Listen „Alle“ und auf der Handy-Seite bei Kategorien und Sendern.
- Sichtbarkeit (Langdruck auf Sender oder Kategorie): Zuerst wählst du „Nur dieser Sender/diese Kategorie“ (ein- oder ausblenden wie bisher) oder „Alle“. „Alle“ zeigt alle Kategorien bzw. alle Sender der Kategorie mit Schaltern; der Schalter „Alle“ ganz oben blendet alle aus und wieder ein. So holst du ausgeblendete Kategorien und Sender auch ohne Umweg zurück.
- Handy-Seite: Bei den Live-TV-Kategorien gibt es den Knopf „Sender“. Er zeigt die Sender der Kategorie mit Schaltern (auch „Alle“) und dem EPG-Namen, der sich dort ändern oder zurücksetzen lässt.
- Backup: Ausgeblendete Sender, die eigene Sender-Reihenfolge und geänderte EPG-Namen gehören jetzt zum Teil „Kategorien“.

## 2.0.1

- Live-TV: Langes Drücken von OK auf einen Sender im Programmführer öffnet ein Menü: Verschieben (mit ▲/▼ innerhalb der Kategorie, OK oder Zurück beendet), Sichtbarkeit (ein- oder ausblenden) und „EPG-Name ändern“ (der Name bzw. die XMLTV-ID, unter der der Sender im XMLTV-EPG gesucht wird, z. B. bei doppelten EPG-Einträgen). Ausgeblendete Sender erscheinen mit „Ausgeblendete Kategorien vorübergehend anzeigen“ wieder.
- Kategorien: Langes Drücken öffnet ein Menü mit Verschieben (Live-TV mit ▲/▼, Filme und Serien mit ◀/▶ direkt in der Liste), Sichtbarkeit und – mit PIN – Sperren. „Kategorien verwalten“ bleibt wie bisher.
- Live-TV: Die Stream-Auswahl in den Einstellungen und die Meldung beim Senderwechsel oben rechts zeigen „Portal N · Qualität (z. B. FHD/UHD) · Portal“, damit klar ist, welcher Stream läuft.
- Suche: „Suchverlauf löschen“ ist mit der Fernbedienung erreichbar: vom ersten Eintrag nach oben, noch einmal nach oben ins Suchfeld.
- Suche: Neben „Serien“ gibt es den Knopf „Letzte Suchen“. Die Tastatur schließt jetzt mit jeder Abschlusstaste, auch ohne Eingabe; dann geht der Fokus auf den Suchverlauf.
- Suche: Nach dem Suchen (auf Fire TV der Tastaturknopf „Weiter“, sonst „Suchen“, oder ein Eintrag aus dem Verlauf) und nach dem Schließen der Tastatur geht der Fokus auf „Live-TV“ bei den Ergebnissen statt nach oben.
- Vollbild: Startet gar kein Stream mehr, steht die Fehlermeldung jetzt auch im Vollbild – mit dem Grund (z. B. „HTTP 403“) – statt eines schwarzen Bildschirms. Beim Wechsel zwischen Streams erscheint nichts. Das betraf auch den Fall, dass schon der Stream-Link nicht geholt werden konnte.
- Quellen: Die Anzahl von Live-TV, Filmen und Serien steht jetzt neben dem Status über dem Portal statt im Rahmen – so ist die Portaladresse wieder ganz zu sehen.
- Neu: „Senderwechsel automatisch bei Fehlern“ (Wiedergabe, auch per Handy, Standard: an wie bisher). Ausgeschaltet wählst du beim Start eines Senders mit mehreren Streams selbst aus einer Liste, und StreamWatch wechselt nie von allein. Bei einem Fehler zeigt die App wahlweise wieder die Liste oder tut nichts; dann kommt die Liste beim nächsten Start. Die Einstellungen zum automatischen Wechsel erscheinen nur, wenn er an ist.
- Neu: Autostart (Einstellungen → Allgemein, auch per Handy). StreamWatch startet auf Wunsch beim Einschalten des Geräts und/oder beim Aufwecken aus dem Standby. Dafür braucht die App die Berechtigung „Über anderen Apps einblenden“; auf Android TV (z. B. Shield) führt ein Knopf direkt dorthin, auf Fire TV lässt sie sich einmalig über einen Computer setzen.
- Neu: Smart Home mit Home Assistant (eigener Bereich in den Einstellungen, auch per Handy). Die App sucht Home Assistant im Heimnetz und steuert die gewählten Lampen, Schalter oder Szenen: bei Wiedergabe aus oder gedimmt, bei Pause nach einigen Sekunden an, bei Stopp oder Ende an – für Filme, Serien und/oder Live-TV, immer, zu festen Zeiten oder bei Dunkelheit (Sonnenuntergang aus Home Assistant, mit Vorlauf). Eingeschaltet wird nur, was StreamWatch vorher ausgeschaltet hat. Im Backup ist Smart Home schon zu sehen, kommt aber erst später hinein.
- Smart Home: Für Wiedergabe, Pause, Stopp/Ende und Raucherpause gibt es je eine eigene Seite. Dort stellst du jede Lampe einzeln ein: Die Zeile „Schalten“ wechselt zwischen „unverändert lassen“, „aus“ und „an“ – dimmbare mit eigener Helligkeit, mit einer Palette für Farbtemperatur und (bei Farblampen) Farbe. Rollos gehen auf oder zu. Pause und Stopp werden immer gesendet, auch wenn das Licht zwischendurch von Hand geschaltet wurde; beide Verzögerungen sind einstellbar (bis 30 s). Beim Sender- oder Folgenwechsel wird die Stopp-Szene nicht ausgelöst. Zusätzlich lassen sich die Wochentage wählen.
- Raucherpause: Im Vollbild erscheint unten ein Zigaretten-Knopf, sobald die Raucherpause eingerichtet ist. Er pausiert und startet ihre Szene (z. B. Rollo auf); bei Play kommt alles genau auf den vorherigen Stand zurück. Gilt für Filme und Serien, unabhängig von Uhrzeit und Wochentag.
- Handy-Seite „Sperren“: aufgeteilt wie am Gerät in Kindersicherung und Einstellungsschutz, jeweils mit eigener PIN (oder derselben). Die Bereiche (Live-TV, Filme, Serien anzeigen) lassen sich auch ohne PIN einstellen. Die PIN des Einstellungsschutzes lässt sich jetzt auch per Handy festlegen, ändern und entfernen.
- Programmführer: Schlug der Abruf beim Portal einmal fehl oder kam leer zurück, blieb das bis zu 6 Stunden so – man musste von Hand aktualisieren. Jetzt wird es nach 10 Minuten erneut versucht, und alle 15 Minuten wird nachgeladen, was veraltet ist.
- Programmführer: hält jetzt einen Tag zurück und einen Tag voraus (bisher 2 Stunden zurück). Beim Nachladen bleiben die schon gelaufenen Sendungen erhalten, alles Ältere fällt heraus – der Speicher wird überschrieben und wächst nicht. „Früher“ blättert bis zu 24 Stunden zurück.
- Handy-Seite: Backups lassen sich auch dort mit Passwort erstellen und geschützte Backups einspielen. Das Passwort geht über die verschlüsselte Verbindung direkt ans Gerät.
- Handy-Seite: PIN-Abfragen sind eine eigene Seite mit großem Ziffernblock statt der Handy-Tastatur; die Leiste unten ist dabei verdeckt.
- PIN ändern per Handy: Nach der aktuellen PIN ging die neue PIN immer als „falsch“ zurück – das Handy prüfte weiter gegen die alte. Jetzt läuft die ganze Änderung über eine Verbindung, und das Handy zeigt jeden Schritt: aktuelle PIN, dann Zahlen oder Text, die Länge (4, 6, 8 oder eigene), neue PIN eingeben und wiederholen; OK speichert.
- Neue App-Sprachen: Lettisch, Litauisch, Ungarisch, Niederländisch, Norwegisch, Schwedisch, Slowakisch und Slowenisch.
- Fließender Portalwechsel: Der Abstand zwischen zwei Portalen wird jetzt pro Sender gelernt und erst verwendet, wenn zwei Messungen übereinstimmen. Das Standbild beim Wechsel dauert höchstens 3 Sekunden (vorher bis zu 9).
- Diagnose: Bricht ein Stream nach dem Wechsel ab, steht dabei, wie lange seine Aufnahme lief und warum sie endete.
- Timeshift und fließender Portalwechsel: Die Aufnahme ruft den Stream jetzt genauso ab wie der Player. Manche Portale hatten die Aufnahme abgelehnt („HTTP 406“), sodass der Sender sofort auf ein anderes Portal sprang. Die Verbindung wird beim Umschalten gleich geschlossen.
- Hakt das Bild während Timeshift (Dekodierfehler), startet die Wiedergabe einmal neu am Live-Rand der Aufnahme, statt das Portal zu wechseln. Ist die Aufnahme selbst beendet, wird sofort gewechselt statt erst neu geladen.
- Serien → „Weiter schauen“: Ist diese Woche eine neue Folge erschienen und schon im Portal, steht die Serie vorne und zeigt „Neue Folgen“. Fehlt die Folge im Portal noch, gibt es keinen Hinweis (die App schaut alle 3 Stunden nach). „Zuletzt gesehen“ bleibt nach dem letzten Anschauen sortiert.
- Serien → „Bald verfügbar“: zeigt jetzt den Start der nächsten Staffel (z. B. „S3 · Do, 04.12.“), nur bei Serien, die du schaust. Das klappt mit Trakt, mit TMDB und ohne beides über TVmaze. Nur ein Hinweis – ob das Portal sie dann gleich hat, ist noch offen.
- Backup: Beim Speichern kann die Datei mit einem Passwort geschützt werden (mind. 8 Zeichen). Dann ist sie wirklich verschlüsselt, und ohne das Passwort lässt sie sich nicht öffnen. Ohne Passwort bleibt alles wie bisher; alte Backups lassen sich weiter einspielen.
- Intro-Erkennung: Der Vorspann wird jetzt in den ersten 10 Minuten gesucht (vorher 5) – für Serien mit langem Einstieg wie Tulsa King.
- Technik: Kotlin 2.4.
- Diagnose: Die Suche nach neuen Folgen vermerkt Funde und Fehler (nur Anzahlen, keine Serientitel).
- Aufgeräumt: alle Warnungen des Compilers und von Android Lint behoben (u. a. Passwortfelder auf die neue sichere Eingabe umgestellt, Fokussteuerung der Einstellungen auf die neue Schnittstelle, ungenutzte Startsymbole entfernt, slowenische Mehrzahl korrigiert).
- Aufgeräumt: über 40 nicht mehr verwendete Texte in allen Sprachen entfernt, dazu ungenutzte Farben und Symbole.
- Sicherheit: Der Hinweis zum Backup sagt jetzt klar, dass die Datei Zugangsdaten enthält und sicher aufbewahrt werden muss (sie lässt sich ohne Passwort auf jedem Gerät öffnen).
- Technik: Player (Media3 1.11), Oberfläche (Compose), Netzwerk (OkHttp 5) und weitere Bibliotheken auf den aktuellen Stand gebracht – mit den Sicherheits- und Fehlerkorrekturen der neuen Versionen.

## 2.0.0

Neue Oberfläche: StreamWatch wurde seit dem Anfang komplett überarbeitet.

Bedienung und Aussehen:
- Einheitliche Knöpfe in der ganzen App: Angewählt wird die Fläche heller und bekommt einen Rahmen in der Akzentfarbe; Ausgewähltes zeigt das Symbol in der Akzentfarbe. Dialogknöpfe sind kleine Karten.
- Neue Wiedergabeleiste wie bei Netflix und Prime: vorherige Folge – zurückspulen – Play/Pause – Stopp – vorspulen – nächste Folge, alle rund im gleichen Stil. Bei Filmen und Timeshift springen die äußeren Knöpfe 10 Minuten. Was nicht geht, wird ausgeblendet; Untertitel nur, wenn der Stream welche hat.
- Zurück aus dem Vollbild führt dorthin, wo der Titel geöffnet wurde – nie in die Einstellungen. Zurück von Film- und Seriendetails landet auf dem zuletzt gewählten Titel.
- Programmführer: durchgehende Zeitlinie mit wählbarer Farbe; die abgelaufene Zeit liegt unter einem Schleier, dessen Art und Stärke einstellbar sind.
- Neue Seite „Neuigkeiten“ unter „Über StreamWatch“.
- Neue App-Sprachen: Tschechisch und Dänisch. Die Handy-Seite hat den App-Stil und alle neuen Einstellungen.

Live-TV:
- Timeshift (optional): Live-TV pausieren und zurückspulen, 15, 30 oder 60 Minuten; „● Live“ springt zurück.
- Puffer (optional) in vier Stufen.
- Zuverlässigerer Portalwechsel: Springt oder hängt ein Stream, wechselt die App sofort; genau diese Variante wird 6 Stunden lang zuletzt versucht. Der Ersatz kommt bevorzugt von einem anderen Portal, ähnlich gute Streams werden gemischt, und bevor aufgegeben wird, gibt es eine zweite Runde.
- Fließender Portalwechsel (experimentell, eigener Schalter): Bei Störungen wird das Ersatzportal schon im Hintergrund aufgenommen, und es geht an derselben Stelle weiter.
- Die Senderinfo erscheint bei jedem Umschalten im Vollbild; die Senderliste bleibt nach Updates erhalten.

Filme und Serien:
- Kategorien wie „Beliebt“ oder „Im Kino“ laden deutlich schneller.
- „Forced“-Untertitel werden zuverlässig gewählt. Ohne Ton oder nur mit fremdsprachigem Ton wird zu einem anderen Portal gewechselt oder ein Hinweis gezeigt.

Updates und Diagnose:
- „Nach Updates suchen“ behält den Fokus; bei einem GitHub-Anfragelimit nennt die App die Wartezeit.
- Der Diagnosebericht nennt den Grund jedes automatischen Portalwechsels.

## 1.0.98

- Behoben: Nach dem Start im Vollbild ließ sich nicht umschalten – die Tasten nutzten noch die beim Start leere Senderliste. Jetzt gilt immer die aktuelle Liste.
- Serbisch (lateinisch): falsche Großschreibung von „Nj“, „Lj“ und „Dž“ mitten im Wort korrigiert.

## 1.0.97

- Filme und Serien: „Mein Bereich“ ersetzt Weiter schauen, Bald verfügbar, Merkliste und Verlauf. Er steht vorne in der Kategorie-Leiste und zeigt Reihen mit Postern: Weiter schauen, Merkliste, (bei Serien) Bald verfügbar und Zuletzt gesehen.
- „Mein Bereich“ hat ein eigenes Symbol; neue Folgen gefolgter Serien stehen als Zahl im Kreis daneben (wie bei „Einstellungen“).
- Handy-Seite: folgt der App-Sprache (17 Sprachen), mit Backup, Entsperren per PIN oder Passwort und den neuen Einstellungen.
- Startseite: Unter Allgemein lässt sich wählen, ob die App mit Live-TV, Filmen oder Serien startet. Filme und Serien öffnen die erste Kategorie; „Letzten Sender beim Start abspielen“ gibt es dann nicht, es wird nichts abgespielt.
- Neu: „Letzten Sender im Vollbild starten“. Die App startet dann sofort im Vollbild (ohne kurz den Guide zu zeigen) und blendet oben links einmal die Senderinfo ein. Ausgeschaltet läuft der Sender im Guide-Vorschaubild.
- Behoben: Nach dem Start im Vollbild ließ sich nicht umschalten (und die Senderinfo zeigte keine Programmdaten), bis man das Vollbild einmal verlassen hatte.
- Sperren: Statt einer PIN aus Ziffern lässt sich auch ein Passwort festlegen („Passwort statt Ziffern“). Ist eine PIN oder ein Passwort gesetzt, muss es nach dem Scannen am Handy eingegeben werden, bevor dort etwas einstellbar ist. Bei gesperrten Einstellungen bietet die PIN-Abfrage „Per Handy einstellen“ – am Fernseher ist dann nur der QR-Code zu sehen, nicht was am Handy geändert wird.
- Neu unter Allgemein: „Eingaben nur per Handy“ (standardmäßig aus). Dann werden PINs, Passwörter, Portale und die Trakt-API nur am Handy per QR-Code eingegeben; die Suche bleibt bei der Tastatur.
- Zurück-Taste: In Filmen und Serien bleibt immer eine Kategorie offen (vorher wurde der untere Bereich schwarz). Zurück führt zur Startseite und von dort aus der App.
- Obere Leiste: Die aktuelle Seite zeigt das Symbol in der Akzentfarbe (ohne Symbole die Schrift) statt des Strichs.
- Live-TV: Die Senderliste steht beim Start deutlich schneller bereit. Die App merkt sich, wie sie die Sendernamen (Land, Qualität, Kategorie) gelesen hat, statt bei jedem Start alle neu zu zerlegen – bei rund 60 000 Sendern dauerte das auf dem Fire TV Stick etwa 45 Sekunden. Nach einem App-Update wird einmal neu gerechnet.
- Diagnose: „Diagnosebericht in ‚Download‘ speichern“ legt den Bericht ohne Ordnerauswahl im Download-Ordner ab – auch auf Fire TV, das keine Ordnerauswahl hat.
- Trakt: Ist schon eine Trakt-API gespeichert (beim Kinderkonto die des Admins), erscheint direkt der QR-Code statt der Eingabefelder; „Trakt-API ändern“ zeigt sie bei Bedarf.
- Einstellungen: Nach rechts in die Zeilen geht es beim ersten Mal zur obersten Zeile, danach zur zuletzt benutzten des Bereichs (vorher sprang der Fokus z. B. bei „Sperren“ nach unten). Nach dem Schließen einer Seite steht der Fokus wieder auf der Zeile, die sie geöffnet hat; neu geöffnete Einstellungen beginnen wieder oben.
- Behoben: Absturz beim Öffnen der Nutzungsbedingungen in den Einstellungen.
- Suche: Bei leerem Suchfeld stehen die letzten Suchen (Standard 10). OK sucht erneut, langes OK entfernt einen Eintrag, „Suchverlauf löschen“ leert die Liste. Unter Allgemein: Suchverlauf speichern (aus löscht ihn), Anzahl der Einträge (5–30) und Suchverlauf löschen. Das Kinderkonto hat einen eigenen Verlauf.
- Backup (Daten & Diagnose, ersetzt „Portale sichern“): „Backup erstellen“ und „Backup importieren“, jeweils mit Auswahl – Alles oder einzeln Portale, Einstellungen, Kategorien und Länder, Sperren/PINs/Kinderkonto, Trakt und TMDB, EPG-Quellen sowie Fortschritt/Verlauf/Merkliste/Favoriten. Die Datei ist verschlüsselt und wird im Download-Ordner gespeichert (oder an einem gewählten Ort, wo das Gerät eine Auswahl hat). Nach dem Import startet die App neu; Portale kommen zu den vorhandenen hinzu. Alte Portal-Dateien lassen sich weiterhin importieren.

## 1.0.96

- App-Updates: Die Markierung für ein neues Update steht wieder als kleine „1“ oben rechts neben „Einstellungen“ (in 1.0.95 ersetzte sie den Text).

## 1.0.95

- Kinderkonto: „Trakt für <Name>“ nutzt die Trakt-Kennung des Admins, auch wenn dessen Konto noch mit der früher eingebauten Kennung verbunden ist; eine eigene API muss dann nicht eingegeben werden.
- App-Updates: Mit „Beim Start automatisch nach Updates suchen“ wird jetzt bei jedem Start und danach alle 6 Stunden gesucht. Eine neue Version zeigt die Markierung an „Einstellungen“; beim Öffnen geht es direkt zum Update.

## 1.0.94

- Kinderkonto: „Trakt für <Name>“ öffnet sich wieder (lag hinter der Kinderschutz-Seite) und erscheint nur, wenn beim Admin ein Trakt-Konto verbunden ist. Das Kinderkonto nutzt dieselbe Trakt-API; ist keine gespeichert, wird sie einmal eingegeben.

## 1.0.93

- Live-TV: Beim Wechsel der Quelle oder des Senders bleibt das letzte Bild stehen, statt schwarz zu werden. Der nächste Stream wird schon vorbereitet, sobald der laufende hakt.
- Live-TV: Hänger werden besser erkannt – ein stehendes Bild (auch wenn nur der Ton weiterläuft) und Streams, die immer wieder ein paar Sekunden zurückspringen, führen zum Wechsel. Gut laufende Streams werden seltener grundlos gewechselt: langes Puffern zählt nur innerhalb von drei Minuten, kurze Verbindungsfehler laden erst denselben Stream neu.
- Live-TV: Die App merkt sich je Sender, welches Portal am besten lief, und startet beim nächsten Mal damit.
- Portale: Hinweis vor dem Ablauf und nach dem Ablauf (je einmal, mit OK oder Zurück bestätigen). In den Quellen sind bald ablaufende Portale gelb, abgelaufene rot markiert. Ab wann der Hinweis kommt, ist unter Quellen einstellbar (1–14 Tage, 1–3 Wochen oder 1 Monat; voreingestellt 1 Woche), auch am Handy.
- Benutzerkonten: Neben dem Admin-Konto kann ein Kinderkonto angelegt werden (Sperren → Kinderschutz). Es sieht nur freigegebene Bereiche und Inhalte passend zur Altersgrenze und kommt nicht in die Einstellungen. „Abmelden“ oben im Menü wechselt das Konto, zum Admin nur mit PIN. Beim Start: Benutzer auswählen, Admin (mit PIN) oder Kinderkonto. Jedes Konto hat seine eigene Farbe; das Kinderkonto kann die Daten des Admins mitnutzen oder eigenen Fortschritt, eigene Merkliste und ein eigenes Trakt-Konto haben.
- Sperren (früher Kindersicherung): Einstellungsschutz mit eigener oder gleicher PIN wie der Kinderschutz – Einstellungen, Portale und Kategorien lassen sich einzeln sperren. Live-TV, Filme und Serien lassen sich ausblenden; ein Bereich bleibt immer.
- Trakt: Zum Verbinden trägt jeder seine eigene Trakt-API (Client ID und Client Secret) ein. Bereits verbundene Konten laufen unverändert weiter.
- Einstellungen: Konten und Synchronisierung enthält jetzt auch die Filmdatenbank (TMDB). Neuer Bereich „Daten & Diagnose“ mit Portal-Sicherung und Diagnosebericht; „Über“ zeigt nur noch App-Infos und die Nutzungsbedingungen. Links aus den Einstellungen wirkt wie Zurück und bleibt im zuletzt offenen Bereich.
- Farben: 40 Akzentfarben zur Auswahl; neben der Beispielansicht wie bisher, die neuen darunter über die ganze Breite.
- Farbverläufe: Zweite Palette mit 40 Farbverläufen (pro Konto wählbar). Fokus-Rahmen, Auswahlbalken und Schalter zeigen den Verlauf.
- App-Sprache: Unter Allgemein → App-Sprache lässt sich die Sprache der Oberfläche wählen (Standard: Systemsprache, sonst Englisch). Verfügbar: Deutsch, Englisch, Türkisch, Polnisch, Russisch, Arabisch, Rumänisch, Kroatisch, Bosnisch, Serbisch (kyrillisch und lateinisch), Spanisch, Französisch, Italienisch, Portugiesisch (Brasilien), Albanisch und Ukrainisch; weitere folgen. Bei Arabisch wird gefragt, ob die Oberfläche gespiegelt werden soll. Neue Installationen fragen beim ersten Start zuerst nach der Sprache, danach kommen die Nutzungsbedingungen in dieser Sprache. Auch Status- und Fehlermeldungen (z. B. beim Trakt-Abgleich) sind übersetzt; die Handy-Seite ist noch deutsch.
- Kinderschutz: Erotik- und Kinderkategorien werden auch in Portal-Listen anderer Sprachen erkannt (z. B. Türkisch, Polnisch, Russisch, Arabisch).
- PIN-Eingabe: Die Zifferntasten der Fernbedienung tippen die PIN direkt ein. Neu: „Mit dem Handy eingeben“ zeigt einen QR-Code – die PIN wird dann verdeckt am Handy getippt und verschlüsselt übertragen, am Fernseher sieht sie niemand.
- App-Updates: Die Änderungen im Update-Hinweis lassen sich mit der Fernbedienung durchscrollen (vom Knopf nach oben). Ist ein neues Update da, öffnen sich die Einstellungen einmal direkt mit dem Update-Fenster.
- Download: Die APK heißt jetzt StreamWatch-<Nummer>.apk. Übergangsweise liegt sie zusätzlich unter dem alten Namen bei, damit ältere Versionen das Update finden.
- Neue Installationen zeigen beim ersten Start die Nutzungsbedingungen, die akzeptiert werden müssen.

## 1.0.92

- Quellen: Neben jedem Portal zeigt „Kategorien“ die Kategorien so, wie der Anbieter sie liefert – für Live-TV, Filme und Serien, mit erkanntem Land und Anzahl, oben zusammengefasst nach Ländern. So sieht man vor der Gruppierung, welche Länder ein Portal enthält. Auch am Handy bei den Portalen.

## 1.0.91

- Portale: Der Schalter zum Aktivieren/Deaktivieren sitzt jetzt im Rahmen des Portals; „Bevorzugen“ hat rechts daneben einen eigenen Rahmen.
- Filme und Serien: Beim automatischen Wechsel auf ein anderes Portal werden nur Versionen aus den gewählten Ländern genommen. Hat ein Stream nur Ton in einer Sprache, die zu keinem gewählten Land passt (z. B. Türkisch bei Deutschland), wird das nächste Portal versucht.
- App-Updates: Neuer Schalter „Beta-Versionen erhalten“ (standardmäßig aus, auch am Handy). Betas sind Vorabversionen zum Ausprobieren; ohne den Schalter werden wie bisher nur fertige Versionen angeboten.

## 1.0.90

- Bevorzugtes Portal: In der Portalliste (und am Handy) lässt sich ein Portal mit „Bevorzugen“ markieren. Es wird für Live-TV, Filme und Serien zuerst verwendet; klappt es nicht, werden die anderen Portale automatisch versucht.
- Filme und Serien: Neben „Gesehen-Status“ gibt es den Knopf „Portal“, wenn der Titel auf mehreren Portalen liegt. Ein Film startet direkt über das gewählte Portal; bei einer Serie gilt die Wahl für die Folgen. Dort lässt sich das Portal auch bevorzugen.
- Vollbild: Das Zahnrad öffnet ein Menü mit Geschwindigkeit, Tonspur und Portal. So lässt sich laufende Wiedergabe auf ein anderes Portal umschalten; Filme und Folgen machen an derselben Stelle weiter.
- Kein Ton: Hat ein Stream keinen abspielbaren Ton, startet die App ihn automatisch über das nächste Portal. Gibt es keines mehr, erscheint ein Hinweis.
- Untertitel: Forced-Untertitel werden jetzt auch bei Filmen und Live-TV automatisch eingeschaltet (vorher nur bei Serien). Erkannt werden auch Spuren, die nur „Forced“ bzw. „erzwungen“ heißen. Die Untertitel-Taste gibt es jetzt auch bei Live-TV.
- Zurück-Schaltflächen: Alle Zurück-Knöpfe auf dem Bildschirm (auch in der Info im Vollbild und im Programmführer) folgen der Einstellung „Zurück-Schaltfläche auf dem Bildschirm anzeigen“.
- Live-TV: „Wiedergabe stoppen“ im Programmführer entfällt.
- Behoben: Zurück aus „Quellen“ oder „Kategorien“ (und in den Einstellungen) konnte die App beenden, weil die App sich fälschlich noch im Programmführer wähnte.
- Einstellungen: Zurück geht immer einen Schritt zurück – aus einer Unterseite zu den Zeilen der Rubrik, aus den Zeilen zur Rubrikenleiste und von dort zum zuletzt genutzten Bereich (Live-TV, Filme, Serien).
- App beenden: Neue Einstellung unter Allgemein (auch am Handy). Standard ist eine Abfrage, die man bestätigen muss; wahlweise zweimal Zurück drücken oder ohne Bestätigung.
- Farben: 20 Akzentfarben statt 5. Unter Darstellung → Akzentfarbe gibt es eine Farbpalette mit einer Beispielansicht daneben; sie zeigt die Farbe, auf der der Fokus steht, OK übernimmt sie. Auf hellen Farben (z. B. Gelb) ist die Schrift dunkel.
- Handy-Seite: zeigt das StreamWatch-Logo und übernimmt die in der App eingestellte Akzentfarbe; die Farben lassen sich dort als Farbfelder wählen.
- Per Handy einstellen: Jetzt mit allen Einstellungen des Geräts – EPG-Quelle und eigene XMLTV-Quellen, EPG jetzt aktualisieren, Programmführer und Senderliste gestalten, Sendervarianten innerhalb des Portals zusammenführen, alle Portale aktualisieren, App-Updates, TMDB-Token, Trakt verbinden/synchronisieren/trennen und bevorzugtes Portal. Intro- und Abspannzeiten erscheinen nur bei „Feste Zeit“, die Nachfrage-Anzahl nur bei eingeschalteter Nachfrage. Nur am Gerät bleiben Diagnose sowie Portal-Export und -Import, weil sie Dateien auf dem Gerät brauchen.

## 1.0.89

- Neu: Per Handy einstellen (Einstellungen → Allgemein). Das Gerät zeigt einen QR-Code; damit lassen sich im Handy-Browser Portale hinzufügen, aktivieren und entfernen, Länder und Kategorien für Live-TV, Filme und Serien ein- und ausblenden, Kategorien sperren, PIN und Kindersicherung sowie die übrigen Einstellungen ändern – im Heimnetz und unterwegs. Die Verbindung ist Ende-zu-Ende verschlüsselt und endet mit „Zugriff beenden“, beim Verlassen der Seite oder App und nach 15 Minuten ohne Änderung.
- Portale: Der Schalter direkt an der Portalzeile aktiviert bzw. deaktiviert das Portal; die eigene Zeile dafür entfällt.
- Ohne Portal: Beim Einrichten (Startdialog und Portal-Eingabe) gibt es „Per Handy einrichten“. Nach dem Laden fragt das Handy nach den Ländern; mit „Übernehmen“ wird die Auswahl ans Gerät gesendet. Länder werden am Handy erst gesammelt und dann gemeinsam übernommen.
- Am Handy lassen sich vorhandene Portale bearbeiten (Adresse, MAC) und „Quellen zusammenführen“ direkt bei den Portalen ein- und ausschalten.
- Während der Zugriff per Handy läuft, zeigt das Gerät nur QR-Code und Verbindungsstatus; was am Handy eingestellt wird und Fragen wie die Länderauswahl erscheinen nur am Handy. Mit „Fertig – Zugriff beenden“ am Handy endet die Sitzung und das Gerät wechselt zu Live-TV. Die Sitzung endet sonst nur durch Beenden am Gerät, beim Verlassen der App oder nach 15 Minuten ohne Aktivität.

## 1.0.88

- Behoben: Einstellungs-Unterseiten (z. B. „Tasten und Gesten belegen“, EPG, Folgen, TMDB, Programmführer gestalten) schlossen sich beim Öffnen sofort wieder und die Einstellungen sprangen zu „Allgemein“. Die Unterseite öffnet sich jetzt zuverlässig und bekommt den Fokus.

## 1.0.87

- Einstellungen: Quellen, Kategorien, App-Updates, Trakt und Info im neuen Stil (Zeilen mit Schaltern/Werten). Quellen und Kategorien erscheinen rechts neben der Rubrikenleiste. Das Änderungs-Popup bei Updates bleibt.
- Zurück aus den Einstellungen führt immer zum zuletzt genutzten Bereich (Live-TV, Filme, Serien); schnelles mehrfaches Zurück beendet die App dabei nicht mehr.
- PIN-Tastatur: Ziffern mittig in den Tasten. Beim Festlegen wird die Länge gewählt (4, 6, 8 oder benutzerdefiniert, mindestens 4); beim Eingeben wird nach der festgelegten Länge automatisch bestätigt.
- Programmführer: Das Play-Symbol des laufenden Senders steht rechts am Rand.
- App-Updates: Die automatische Suche nach Updates ist standardmäßig eingeschaltet (nur suchen, installiert wird erst nach Bestätigung; abschaltbar). Neben „Nach Updates suchen“ steht die letzte Prüfung mit Datum und Uhrzeit.

## 1.0.86

- Behoben: 1.0.85 ließ sich auf Android 11 (z. B. NVIDIA Shield) nicht starten („VerifyError“). Der Hauptbildschirm übergab seine sehr vielen Zustände als Parameter an einzelne Funktionen; ab einer Größe lehnt Android den erzeugten Code ab. Diese Werte liegen jetzt in Feldern (Compiler-Einstellung für Lambdas); der Start wurde auf der Shield mit einem Release-Build geprüft.

## 1.0.85

- Kindersicherung (neue Rubrik in den Einstellungen): PIN festlegen, Einstellungen per PIN schützen, Erotik-Kategorien automatisch sperren, einzelne Kategorien über „Kategorien verwalten“ sperren, gesperrte Inhalte bis zum Beenden der App freigeben.
- Kindermodus mit Altersstufe (FSK 0/6/12/16/18): nur Kinder- und Familienkategorien (ab FSK 16 alle außer Erotik), Erotik immer ausgeblendet. Filme und Serien werden beim Öffnen anhand der Altersfreigabe (TMDB, sonst Trakt) geprüft; unbekannte Freigabe bleibt gesperrt und lässt sich per PIN einmalig freigeben. Beenden nur mit PIN – wahlweise eigene Kindermodus-PIN oder dieselbe wie für die Einstellungen.
- Filme und Serien zeigen in den Details die Altersfreigabe (z. B. „FSK 12“).
- StreamWatch-Logo (Play-Symbol mit Schriftzug, transparenter Hintergrund) statt reinem Text in der oberen Leiste und im Menü.
- Programmführer: Der laufende Sender bekommt zusätzlich zur Umrandung ein kleines Play-Symbol in Schriftfarbe.
- Einstellungen: Unterseiten (Programmführer gestalten, Senderliste, EPG, Folgen, Steuerung, TMDB) öffnen sich nicht mehr als Popup, sondern ersetzen rechts die Zeilen der Rubrik – im selben Stil mit Schaltern und Werten. Zurück führt erst zur Rubrik, dann zum zuletzt genutzten Bereich (Live-TV, Filme oder Serien).
- Besetzung: Filme aus der Filmografie eines Schauspielers öffnen sich jetzt (vorher sprang die App zurück). Zurück geht immer genau einen Schritt: Titel → Filmografie → Besetzung → ursprünglicher Titel.
- Filmografie mit denselben Filtern wie die Film- und Serienlisten: Sortierung, Merkliste und Jahre.
- Vollbild Live-TV: Mit „nach unten“ erreicht man aus den Wiedergabeknöpfen wieder das Einstellungs-Zahnrad (die Zeitleiste ist bei Live gesperrt und blockierte den Weg).
- Programmführer: Zeitleiste zeigt Wochentag, Uhrzeit und Datum mit Jahr (z. B. „Mi., 03:12 · 25.11.2026“).

## 1.0.84

- Vollbild: Das Vollbild öffnete sich seit 1.0.82 nicht mehr (Start, langes Zurück, laufenden Sender wählen), weil der normale Bildschirm darübergezeichnet wurde. Behoben.
- Besetzung: Trakt-Suchen per IMDb-/TMDB-Kennung nutzten ein falsches Format und fanden nichts. Mit Trakt-Konto fragt die Besetzung jetzt zusätzlich direkt TMDB. Damit erscheint „Besetzung“ wieder bei Filmen und Serien.
- Programmführer: Überlappende oder doppelte Sendungen der Portale lagen im Raster übereinander. Die Sendungen werden jetzt bereinigt (doppelte Einträge zusammengefasst, jede Sendung endet spätestens beim Beginn der nächsten); Vorschau und Raster zeigen dieselben Daten.
- Programmführer im TiviMate-Stil: Überschrift entfällt; Kategorie, Statusmeldungen und Früher/Jetzt/Später/Nur vorgemerkte stehen gemeinsam in einer festen Zeile, der Ladebalken in einem festen Streifen darüber. Kleinere Vorschau ohne Rahmen, größerer Titel mit Restlaufzeit und längerer Beschreibung, Datum in der Zeitleiste und flachere Zeilen – deutlich mehr Sender sichtbar, nichts verrutscht beim Laden.
- Einstellungen neu aufgebaut: Rubriken mit Symbolen links, Inhalte rechts als Zeilen mit An/Aus-Schalter oder Wertanzeige. Beim Öffnen liegt der Fokus auf der ersten Rubrik; die doppelte Rubrikenliste entfällt, Zurück verlässt die Einstellungen.
- „Bald verfügbar“ erscheint bei Serien nur noch, wenn es tatsächlich angekündigte Folgen gibt.
- Alle Film- und Seriengenres haben ein eigenes farbiges Symbol (Action/Abenteuer, Animation/Anime, Komödie, Horror, Krimi, Doku, Familie, Romantik, Drama, Fantasy, Neu, Beliebt, Kino u. a.).

## 1.0.83

- Behebt, dass das Vollbild nach dem ersten Mal nicht mehr öffnete (langes Zurück, Auswahl des laufenden Senders): Die seit 1.0.81 ausgelagerte Vollbildsteuerung wird wieder bei jeder Aktualisierung der Oberfläche neu aufgebaut.
- App-Updates: Die automatische Suche läuft bei jedem Start (höchstens stündlich) und öffnet kein Fenster mehr. Ein verfügbares Update zeigt einen Hinweis „1“ bei Einstellungen und App-Updates; „Update anzeigen“ öffnet das Update-Fenster.
- Kinokategorien nach Jahr verwenden das ursprüngliche Erscheinungsjahr: Wiederaufführungen (etwa „Zurück in die Zukunft“ 2025) zählen nicht mehr. Die Liste lädt automatisch weitere TMDB-Seiten, bis genug Titel in den Portalen gefunden sind. Der Hinweis „Katalogdaten von TMDB“ über der Kategorie entfällt.
- Gesehen-Status von Filmen: Der Trakt-Abgleich lädt alle gesehenen Filme statt nur der letzten zehn; Filme gelten als gesehen, wenn Trakt sie kennt (über Titel, Jahr, IMDb- oder TMDB-ID), sofern sie nicht in der App als ungesehen markiert wurden. Der Filmverlauf zeigt weiter die letzten zehn.
- Besetzung: Die Abfrage wartet kurz auf die TMDB-Zuordnung und fällt sonst auf Trakt zurück, damit „Besetzung“ zuverlässig erscheint. Schauspielerseiten prüfen Titel, die im gespeicherten Katalog fehlen, gezielt im Portal, sodass vorhandene Filme und Serien gefunden werden.

## 1.0.82

- „Besetzung“ erscheint nur noch, wenn TMDB oder Trakt für den Titel Schauspieler kennen. Die Besetzung wird beim Öffnen der Details im Hintergrund abgefragt und danach ohne erneutes Laden angezeigt; ohne TMDB- und Trakt-Zugang gibt es den Punkt nicht.

## 1.0.81

- Besetzung: Film- und Seriendetails haben einen Punkt „Besetzung“ mit Schauspielern, Fotos und Rollen. Ein Schauspieler zeigt seine Filme und Serien getrennt in zwei Reitern, aber nur, was in den Portalen vorhanden ist. Daten kommen von TMDB, ohne TMDB-Zugang von Trakt.
- Jahresfilter: Überall gleich mit „Alle Jahre“, einzelnen Jahren und „Benutzerdefiniert …“ mit Von- und Bis-Auswahl, in Kategorien wie auf Schauspielerseiten.
- Live-TV, Filme und Serien erscheinen im Hauptmenü nur noch, wenn ein aktives Portal dafür Inhalte hat.
- Interner Umbau: Vollbild-Steuerung und Besetzung liegen in eigenen Funktionen, weil die Hauptansicht die Größengrenze einer JVM-Methode erreicht hatte.

## 1.0.80

- Portaltitel der Form „Name - 2026“ verlieren den übrig gebliebenen Bindestrich. Dadurch werden sie wieder Trakt und TMDB zugeordnet, etwa für den Gesehen-Status („Spider-Man: Brand New Day“).
- Filme haben einen eigenen Bereich „Weiter schauen“ mit angefangenen, nicht abgeschlossenen Filmen. Der Filmverlauf speichert dafür bis zu 200 Einträge; angezeigt werden dort weiterhin die letzten zehn.
- Neue Folgen einer abgeschlossenen Serie bringen sie zurück in „Weiter schauen“ (mit „Neue Folgen“). Findet die regelmäßige Folgenprüfung neue Folgen gesehener oder gemerkter Serien, erscheint die Meldung „Neue Folgen verfügbar“.
- Neuer Serienbereich „Bald verfügbar“: gesehene und gemerkte Serien mit angekündigter nächster Folge, nach Ausstrahlungsdatum sortiert, mit Datum und Folgentitel.
- Favoriten und Merkliste sind zusammengelegt. Die Taste und der Filter „Favoriten“ entfallen; bisherige Film- und Serienfavoriten werden einmalig in die Merkliste übernommen und bei verbundenem Trakt-Konto mit der Trakt-Merkliste abgeglichen.
- Die Suche vergleicht Wörter statt der genauen Zeichenfolge: Groß- und Kleinschreibung, Bindestriche, Doppelpunkte und Satzzeichen spielen keine Rolle mehr („spider-man brand new“ findet „Spider-Man: Brand New Day“). Portale werden nach dem längsten Suchwort gefragt und die Treffer lokal auf alle Wörter eingegrenzt; lokale Treffer bleiben auch erhalten, wenn ein Portal nichts liefert.

## 1.0.79

- Abspann mit Zusatzszene: Die App lernt den Abspann einer Serie aus den letzten fünf Minuten zweier Folgen. Folgt auf den Abspann noch weiteres Material (etwa bei Rick and Morty), erscheint während des Abspanns „Abspann überspringen“; „Nächste Folge“ kommt erst kurz vor dem tatsächlichen Ende mit der eingestellten Vorlaufzeit. Ohne Zusatzszene bleibt es bei „Nächste Folge“ zu Beginn des Abspanns. Zurück blendet den Hinweis aus; übersprungen wird nie automatisch.
- Tastentöne: Die Fernbedienungsnavigation spielt die Navigations- und Bestätigungstöne des Geräts, sofern dessen Systemtöne eingeschaltet sind. Im reinen Vollbild bleibt es still. Abschaltbar unter Einstellungen → Allgemein.
- „Dolby-Ton für Intro-Erkennung selbst dekodieren“ führte zu fehlendem Ton. Der normale Audioausgang des Geräts bleibt jetzt erhalten; die Einstellung greift nur noch, wenn das Gerät einen passenden Decoder besitzt (die NVIDIA Shield hat keinen Dolby-Decoder für Apps und gibt Dolby weiter durch).
- Folgenbeschreibungen, Folgenbilder und Serienbeschreibungen von Trakt erscheinen auch bei lokalisierten Portaltiteln (etwa „Die Simpsons“ zu „The Simpsons“): Die Suche nutzt bekannte IDs aus dem Verlauf und sonst den besten Treffer mit gleichem Erscheinungsjahr. Der Portaltitel bleibt sichtbar.
- Poster und Folgenbilder laden flüssiger: Der Bildspeicher richtet sich nach dem Gerät, Poster belegen nur noch halb so viel Speicher.

## 1.0.78

- Fällt ein laufender Sender aus und die App wechselt zur nächsten Variante, bleibt die aktuelle Ansicht erhalten. Der Programmführer springt dabei nicht mehr ins Vollbild; nur ein noch nicht gestarteter Sender oder Film öffnet wie gewählt das Vollbild.
- Sendergruppen und Kategorien werden schneller aufgebaut: Länder- und Sendernamenserkennung merken sich ihre Ergebnisse, sodass wiederkehrende Kategorienamen und gleiche Sender mehrerer Portale nur einmal ausgewertet werden. Die Diagnose misst die Dauer des Gruppierens.

## 1.0.77

- Behebt „App reagiert nicht“ kurz nach dem Start: Die Ländererkennung aller Sender läuft im Hintergrund statt beim Zeichnen der Oberfläche, und Katalogindizes werden nur einmal statt parallel mehrfach aufgebaut. Der Trakt-Abgleich verwendet je Portal einen eigenen, einmal erstellten Index.
- Eine Serie kann mehrere gelernte Intros haben (bis zu vier), etwa eine lange und eine kurze Fassung oder ein neues Intro einer späteren Staffel. Solange mehrere Fassungen möglich sind, springt „Intro überspringen“ nur bis zum frühesten möglichen Ende und rückt nach, sobald die laufende Fassung feststeht; verlässt die Folge ein erkanntes Intro, wird der Hinweis zurückgezogen. Ein zu kurz gelerntes Intro wird beim nächsten Folgenvergleich korrigiert.
- Zurück blendet „Intro überspringen“ aus; danach spulen Links und Rechts wieder. Ausgeblendet erscheint der Hinweis erst in der nächsten Folge wieder; nach dem Überspringen nur dann, wenn sich das Intro als deutlich länger herausstellt.
- Neue Einstellung „Dolby-Ton für Intro-Erkennung selbst dekodieren“ (standardmäßig aus): Durchgeleiteter Dolby-Ton liefert der App keine Tondaten. Ist die Einstellung an, dekodiert die App den Ton, damit auch die Titelmusik verglichen werden kann; über ARC oder optisch kommt dann unter Umständen nur Stereo an. Wirkt nach einem Neustart.

## 1.0.76

- Der Diagnosebericht wird nach jeder Intro-Suche und beim App-Start zusätzlich im eigenen App-Ordner `Android/data/com.iptvplayer.app/files` abgelegt. Eine Ordnerauswahl ist dafür nicht nötig, was auf TV-Geräten oft nicht möglich ist.

## 1.0.75

- Der Diagnosebericht enthält Messwerte der Intro-Erkennung: Anzahl erfasster Bilder und Tonmuster, die von Bild- und Tonvergleich erkannten Zeitbereiche und den Zustand der Tonanalyse. Titel, Adressen und Inhalte werden nicht aufgezeichnet.

## 1.0.74

- Schnellerer Start mit deutlich weniger Speicher: Die gespeicherte Portalbibliothek wird blockweise ver- und entschlüsselt und als Datenstrom gelesen, statt als Ganzes über den Android-Keystore und als vollständiges JSON-Dokument im Speicher. Das verringert Abstürze auf Geräten mit wenig Arbeitsspeicher wie dem Fire TV Stick.
- Die vorhandene Bibliothek wird beim ersten Start automatisch übernommen; die bisherige Datei bleibt bis zum nächsten erfolgreichen Start als Sicherung erhalten. Der Programm-Cache verwendet dasselbe Format.
- Der Trakt-Abgleich und die Titelzuordnung durchsuchen große Kataloge über einen Index statt Titel für Titel. Merklisteneinträge werden parallel in den Portalen gesucht.
- Bei verbundenem Trakt-Konto zeigen Folgen auch Trakt-Folgenbilder, wenn TMDB keines liefert.

## 1.0.73

- Die Intro-Erkennung beendet ein Intro erst nach mehreren abweichenden Sekunden, damit schnelle Schnitte es nicht vorzeitig abschließen. Bild- und Tonergebnisse werden zusammengeführt. Ein zu kurz gelerntes Intro wird beim nächsten Folgenvergleich automatisch verlängert.
- Bei zusammengeführten Portalen gilt die Länderauswahl jetzt auch für Film- und Seriengenres sowie für die Fassungen eines Titels. Fassungen aus Kategorien anderer Länder, etwa mit englischem Ton oder niederländischen Untertiteln, werden nicht mehr gewählt.
- In den Seriendetails ist Staffel 1 wieder mit Links erreichbar, ohne dass sich die Detailansicht schließt. Dasselbe gilt für die erste Aktion der Detailansicht und die Programmzeitleiste.
- Serien-, Film- und Folgenbeschreibungen verwenden bei verbundenem Trakt-Konto die deutsche Trakt-Übersetzung.

## 1.0.72

- Die Intro-Erkennung vergleicht zusätzlich die Titelmusik. Ein Audio-Fingerabdruck erkennt das Intro auch bei wechselnden Bildern, eingeblendetem Text oder fehlender Bildaufnahme.
- Der Bildvergleich toleriert fehlende Stichproben, Pufferpausen und zeitlichen Versatz zwischen Folgen. Schwarzbilder und Standbilder gelten nicht mehr als Treffer; Fingerabdrücke werden aus Flächenmittelwerten berechnet.
- Ein gelerntes Intro wird bereits nach wenigen Sekunden bestätigt, auch wenn einzelne Bilder abweichen. Die Überspringen-Schaltfläche erscheint dadurch zuverlässig, solange das Intro läuft.
- Intros nach einem längeren Vorspann werden bis zur fünften Minute gesucht.
- Intro-Fingerabdrücke liegen begrenzt in einem eigenen lokalen Speicher außerhalb der Android-Sicherung. Ältere, nicht mehr kompatible Einträge werden entfernt und automatisch neu gelernt; dazu sind wieder zwei angesehene Folgen einer Serie nötig.

## 1.0.71

- Trakt episode summaries now fill missing German TMDB or portal descriptions.
- TMDB still images take priority over generic portal episode posters.

## 1.0.70

- Intro skipping no longer seeks backwards when image matching finishes late.
- Player D-pad order follows the visible settings and subtitle button positions.
- Audio and forced subtitles prefer the device language; non-German overview text is filtered.
- TMDB episode descriptions and still images are loaded for each available season.

## 1.0.69

- Die automatische Intro-Erkennung gleicht Bildfolgen auch bei moderaten Kompressionsabweichungen ab und richtet gelernte Intros zeitlich zuverlässiger aus.

## 1.0.68

- Manuelle Gesehen- und Ungesehen-Markierungen werden an ein verbundenes Trakt-Konto übertragen.
- Der Trakt-Folgenimport übernimmt auch nachträglich markierte Folgen anhand des vollständigen Gesehen-Stands.

## 1.0.67

- Filme, Folgen, Staffeln und Serien lassen sich lokal als gesehen oder ungesehen markieren.
- Nach dem Unterbrechen einer Wiederholung zeigt der Fortschrittsbalken die aktuelle Wiedergabeposition.
- Beim Trakt-Folgenimport erfolgt die Titelzuordnung anhand des gespeicherten Katalogs.

## 1.0.66

- Die Bereinigung des Trakt-Serienverlaufs importiert bereits abgeglichene Daten nicht erneut und zeigt den lokalen Abgleich separat an.

## 1.0.65

- Der Trakt-Abgleich blendet entfernte Serien lokal im Serienverlauf und unter „Weiter schauen“ aus. Gespeicherte Fortschrittsdaten bleiben erhalten.

## 1.0.64

- Im Programmführer hat die Navigation mit der Rechts-Taste in der EPG-Zeitleiste Vorrang vor der allgemeinen Fernbedienungsbelegung.

## 1.0.63

- Behebt einen Absturz beim Öffnen des Players, indem die Untertitel-Schaltfläche in der Media3-Buttonleiste neben den Einstellungen eingefügt wird.

## 1.0.62

- Trakt prüft nach dem ersten Abgleich nur geänderte Bereiche. Neue gesehene Episoden werden seit dem gespeicherten Verlaufscursor importiert; Wiedergabestände werden nur bei geänderter Aktivität neu geladen.
- Outro-Marken aus der Bildanalyse werden pro Folge gespeichert. Die HLS-Prüfung umfasst bis zu acht Minuten vor Ende; stabile Abspannbilder werden auch erkannt, wenn danach ein helles Schlussbild folgt.
- Die Intro-Schaltfläche bleibt nach einer knapp verspäteten Erkennung noch kurz verfügbar.

## 1.0.61

- Die Untertitelauswahl sitzt neben den Player-Einstellungen und verwendet dieselbe Fokusumrandung wie andere Aktionen. Allgemein bleiben Untertitel standardmäßig aus; erzwungene Spuren lassen sich automatisch wählen. Pro Serie kann eine einmalige oder dauerhafte Auswahl gespeichert werden.
- Stalker-EPG fragt das eingestellte Zeitfenster über `get_epg_info` ab, statt pro Sender nur maximal 100 kurze Programme anzufordern. Nicht unterstützende Portale behalten den Kurz-EPG als Rückfallweg.
- Die Startberechnung der zusammengeführten Quellenzahlen läuft erst beim Öffnen der Quellen-Seite und konkurriert nicht mehr mit dem Wiederherstellen des gespeicherten Live-TV-Katalogs.
- Portalprüfungen beginnen parallel zum Aufbau der gespeicherten Senderansicht.
- Unabhängige Trakt-Bibliotheksbereiche werden mit begrenzter Parallelität geladen. Die Fortschrittsanzeige benennt Wiedergabestände für Filme und Folgen getrennt.

## 1.0.60

- Die Startberechnung der zusammengeführten Quellenzahlen läuft erst beim Öffnen der Quellen-Seite und konkurriert nicht mehr mit dem Wiederherstellen des gespeicherten Live-TV-Katalogs.
- Portalprüfungen beginnen parallel zum Aufbau der gespeicherten Senderansicht.
- Unabhängige Trakt-Bibliotheksbereiche werden mit begrenzter Parallelität geladen. Die Fortschrittsanzeige benennt Wiedergabestände für Filme und Folgen getrennt.

## 1.0.59

- D-Pad-Rechts vom fokussierten Sender setzt den Fokus im Programmführer direkt auf den aktuellen Zeitleisteneintrag; die Zeitleiste bleibt anschließend mit Links/Rechts navigierbar.
- Im Live-Vollbild führt D-Pad-Runter von der Zeitachse gezielt zu den sichtbaren unteren Player-Einstellungen. Die Einstellungen bleiben erreichbar, auch wenn Media3 sie zunächst als nicht fokussierbar markiert.
- Der periodische Anbieter-EPG-Abgleich fragt nur sichtbare, ausgewählte, laufende und angeheftete Sender ab. Ein alter Cacheeintrag allein löst keinen erneuten Abruf für alle zuvor besuchten Sender aus.
- Portal-, Stream- und EPG-Snapshots sowie Trakt-Zugangstoken bleiben mit AES-GCM und Android-Keystore geschützt. Die vorhandenen Dateien und Datenbankinhalte werden in diesem Release nicht migriert oder gelöscht.

## 1.0.58

- Beim Starten oder Fortsetzen von Filmen und Serien bleibt die Detailansicht sichtbar, bis Media3 die Wiedergabe tatsächlich startet. Fehler beim Laden führen nicht mehr direkt in einen leeren Vollbildschirm; automatische Folgenwechsel bleiben im Vollbild.
- Der Vollbildplayer bietet für Filme und Serien eine fokussierbare Untertitelauswahl mit erkannter Spur und der Option „Aus“.

## 1.0.57

- Wiederholte Trakt-Verläufe verwenden für bereits verknüpfte Serien den lokal gespeicherten Serien- und Portalbezug, statt beim erneuten Abgleich wieder eine Portalsuche für jede Serie auszulösen.
- Bereits importierte Folgen werden nicht erneut als lokal neu gesehen markiert. Der Fortschritt zeigt jetzt ausdrücklich an, wenn die empfangene Trakt-Historie mit gespeicherten Serien abgeglichen wird.

## 1.0.56

- Einstellungen kehren nach Zurück zum zuvor genutzten Bereich zurück, statt die alte Seitenliste und anschließend den Programmführer zu öffnen. Zurück arbeitet in Film-, Serien- und TV-Unterseiten schrittweise; erst auf der Bereichsübersicht erscheint die Beenden-Bestätigung.
- Laufende Sender sind im Programmführer und in der Vollbild-Senderliste nur mit einer Akzent-Umrandung markiert. Die Flächenhervorhebung bleibt dem aktuellen Fokus vorbehalten.

## 1.0.55

- Trakt verarbeitet importierte Episoden gebündelt pro Serie. Bei einer geänderten Trakt-Aktivität werden die Folgen weiterhin für geräteübergreifende Synchronisierung abgefragt, bereits zusammengehörige Episoden lösen aber nicht mehr für jede einzelne Folge erneut Portalabgleich und Serienzusammenführung aus.

## 1.0.54

- Parallele Portalimporte sichern ihre Ergebnisse und Fortschrittsmeldungen jetzt synchronisiert. Der Abschluss eines Live-, Film- oder Serienimports kann dadurch keine gleichzeitig aktualisierten Bereiche mehr aus dem gespeicherten Portalstand verdrängen.

## 1.0.53

- Automatische vollständige Portalabgleiche beim Start werden pro Quelle auf höchstens einen Abruf in sechs Stunden begrenzt. Dazwischen bleibt der Katalogcache direkt nutzbar und es wird nur der Portalzugang geprüft; eine manuelle Aktualisierung bleibt sofort möglich.
- Die Live-TV-Gruppierung verarbeitet nach der Ländererkennung nur die ausgewählten Länder. Verfügbare Länder werden weiterhin aus dem vollständigen lokalen Quellbestand ermittelt.
- Die Quellen- und Architekturhinweise erklären, dass Stalker-Portale Länder üblicherweise nicht als Serverfilter unterstützen; der Länderfilter spart daher lokale Gruppierungsarbeit, nicht den Download einer vollständigen Senderantwort.

## 1.0.52

- Media3-Steuerleiste verknüpft Zeitstrahl, Untertitel- und Einstellungsaktionen mit expliziten D-Pad-Fokuswegen. Der Untertitelknopf öffnet die verfügbare Spurauswahl einschließlich „Aus“.
- Vor- und Zurückspringen bei Filmen und Serien zeigt den Player-Zeitstrahl und fokussiert den Suchlauf. Suchpunkt, Fortschrittsleiste und Fernbedienungsfokus verwenden die gewählte Akzentfarbe.
- Der Start einer Wiedergabe öffnet den Vollbildplayer unmittelbar. Ein bereits laufender Startversuch kann über „Fortsetzen“ wieder in den Vollbildmodus geholt werden, statt den Aufruf ohne sichtbare Aktion zu beenden.

## 1.0.51

- Quellenverwaltung trennt „Alle Quellen aktualisieren“ von einer Mehrfachauswahl einzelner Quellen; einzelne Portalzeilen haben keine eigenen Aktualisieren-Schaltflächen mehr. Manuelle Aktualisierungen werden während einer Startprüfung eingereiht statt verworfen.
- Gespeicherte Portale werden sofort angezeigt und können während der Hintergrundprüfung weiter bedient werden. Der optionale vollständige Startabgleich läuft im Hintergrund; unveränderte Kataloge lösen keine erneute Gruppierung aus.
- Der Programmführer verbindet Rechts vom fokussierten Sender explizit mit dem aktuellen EPG-Zeitstrahl. Im Wiedergabemenü erscheint auch bei Live-TV Sender, laufender Sendung, Uhrzeit und Kurzbeschreibung.
- Einstellungen öffnen die Rubrikenliste mit Fokus auf der ersten Rubrik. Auf TV-Geräten ist die sichtbare Zurück-Schaltfläche standardmäßig ausgeblendet und kann in den Einstellungen zugeschaltet werden; die Zurück-Taste navigiert weiterhin schrittweise.
- Film- und Seriendetails setzen den Fokus auf die primäre Wiedergabeaktion: Fortsetzen, Film starten oder erste Folge starten.

## 1.0.50

- Neue Portalquellen werden direkt nach erfolgreicher Anmeldung gespeichert; fertig geladene Live-, Film- und Serienbereiche werden einzeln nachgesichert.
- Quellenverwaltung bietet eine Mehrfachauswahl zum Aktualisieren sowie eine eigene Aktualisieren-Schaltfläche pro Portal.
- Fehler beim Wiederherstellen der gespeicherten Portale werden mit ihrer technischen Fehlerklasse intern diagnostiziert, ohne Zugangsdaten oder Portalinhalte zu protokollieren.

## 1.0.49

- Portalaktualisierungen vergleichen gespeicherte Sender, Kategorien und Kataloge mit der Antwort. Unveränderte Daten lösen keine erneute Speicherung oder Sendergruppierung aus; geänderte Inhalte werden übernommen.
- Beim Verlassen des Live-Vollbilds wird der laufende Sender anhand stabiler Kanalmerkmale in seiner Kategorie wiederhergestellt und fokussiert.

## 1.0.48

- Gespeicherte Sender und Kategorien bleiben beim Start die sofort nutzbare Quelle. Standardmäßig prüft der Start nur den Portalzugang; vollständige Kataloge werden nicht bei jedem App-Start neu geladen.
- Vollständige Portalaktualisierung beim Start bleibt optional. EPG-Aktualisierung ist davon getrennt.

## 1.0.47

- Portal-Eingabe bietet zusätzliche MAC-Präfixe sowie ein benutzerdefiniertes Präfix per Textfeld und Hex-Zeichen-Auswahl. Gespeicherte Portale und manuelle HTTP-/HTTPS-Adressen haben getrennte Eingabemodi.
- „Portal laden“ und „Alle Quellen aktualisieren“ verwenden die einheitlichen Fokus-, Hover- und Deaktivierungszustände.
- Die Links-/Rechts-Navigation der oberen Live-TV-Leiste wird nicht mehr von der Tastenbehandlung des Programmführers abgefangen.

## 1.0.46

- Trakt-Merkliste sucht fehlende Film- und Serientitel zusätzlich in den gespeicherten Portalen, damit verfügbare Titel übernommen werden, auch wenn sie im lokalen Katalogcache fehlen.
- Die Live-Navigation lässt rechts/links in der oberen Leiste wieder zwischen Bereichen wechseln. Links aus der Senderkategorie führt zur oberen Navigation statt in ein zweites Seitenmenü.
- Beim Start werden gespeicherte Sender und Kategorien vor dem automatischen Portalrefresh aufbereitet und zuerst bedienbar gemacht.

## 1.0.45

- Trakt prüft vor dem großen Abruf, ob Bibliotheksdaten geändert wurden; unveränderte Daten werden aus dem lokalen Stand übernommen. Folgenfortschritt kommt gebündelt statt mit einer Zusatzanfrage je Serie.
- Trakt-Merkliste wird mit lokalen Film- und Serienquellen abgeglichen; lokale Änderungen markieren die Merkliste für den nächsten Abgleich.
- Portal-, Sendergruppen- und Trakt-Abgleich zeigen ihren Fortschritt in der App.
- Kategorie „Weiter schauen“ zeigt ihren Namen ohne die Zahl der Titel.
- Titel und Beschreibung im Film-/Serien-Player sind heller lesbar. Die Akzentfarbe lässt sich in den Darstellungseinstellungen aus Rot, Blau, Grün, Violett und Orange wählen.

## 1.0.44

- Rechts öffnet Programmdetails nur noch im Live-Vollbild. Im normalen Programmführer bleibt Rechts bei der Zeitleisten- und Listenbedienung.

## 1.0.43

- Live-TV und Einstellungen verwenden durchgehend die gemeinsame dunkle Kartenoptik, eine einheitliche Hauptnavigation und den roten Fokusakzent; das EPG-Zeitraster bleibt erhalten.
- Quellen zeigen TV-, Film- und Serienzahlen pro Portal sowie zusammengeführte Gesamtzahlen ohne doppelte Sender und Titel.
- Trakt lädt gesehene Serien vollständig paginiert, synchronisiert Episodenstände und erkennt den Abschlussstatus pro Serie.
- Neue Serienansicht „Weiter schauen“; abgeschlossene Serien und Filme erhalten keinen Fortsetzen-Button.
- Lokale Anbietersymbole für Prime Video, Disney+ und Peacock ergänzt.

## 1.0.42

- Gemeinsames dunkles Streaming-Design mit rotem Fokusakzent in Live-TV, Filmen, Serien, Einstellungen und Dialogen eingeführt; die Programmzeitleiste bleibt erhalten.
- Film- und Serienkategorien zeigen bis zu zwei beliebte Titel im großen Bildbereich und anschließend die Titel der gewählten Kategorie. „Neu hinzugefügt“ bleibt eine eigene Kategorie und entfällt als zusätzliche Reihe.
- Links/Rechts spulen bei Filmen und Serien nur noch bei ausgeblendeter Steuerleiste. Bei sichtbaren Player-Controls bedienen die Tasten Fokus und Fortschrittsregler.
- Die eingeblendete Player-Info zeigt bei Serien Staffel, Folge und Episodenbeschreibung, bei Filmen Titel und Beschreibung.

## 1.0.41

- Automatische Portalaktualisierung beim Start lässt sich unabhängig von der EPG-Aktualisierung schalten. Gespeicherte Kataloge bleiben während des Hintergrundabgleichs bedienbar und werden bei fehlgeschlagenem Abruf behalten.
- Automatisch deaktivierte, nicht erreichbare Portale werden bei später erfolgreicher Prüfung wieder aktiviert. Manuell deaktivierte Quellen bleiben davon unberührt.
- Trakt importierte Episoden werden direkt in der Episodenliste als gesehen markiert; gespeicherte Episodenfortschritte werden als Balken angezeigt.
- Fokusrahmen und Seitenmarkierung sind in allen gemeinsamen Menüschaltflächen vereinheitlicht; die App öffnet nach einem frischen Start wieder den Live-Bereich.

## 1.0.40

- Poster und Senderlogos werden in einem begrenzten Cache auf dem Gerät abgelegt und nach einem App-Neustart wiederverwendet. Der Cache wird nach 30 Tagen erneuert und auf 48 MB begrenzt; der Bitmap-RAM-Cache ist auf 12 MB begrenzt.
- Unerwartete Fehler während manueller oder automatischer Portalaktualisierungen beenden den Aktualisierungsvorgang mit einer verständlichen Meldung; bereits gespeicherte Inhalte bleiben erhalten.

## 1.0.39

- Auswahlmarkierungen zeigen weiterhin den Seitenstrich; der Rahmen erscheint nur am aktuell fokussierten Element.

## 1.0.38

- Verlauf und Merkliste zeigen Titel in größeren Poster-Karten mit einheitlichem Hintergrund, passend zur Streaming-Startseite.
- Serien-Fortsetzen bleibt im Verlauf auch bei Trakt-Einträgen ohne lokalen Prozentwert sichtbar.

## 1.0.37

- Streaming-Anbieter-Kategorien lassen sich in den Darstellungseinstellungen als Marken-Symbol, Symbol mit Namen oder nur als Name anzeigen.
- Verlauf und Merkliste verwenden weiterhin die Posteransicht. Serien aus dem Trakt-Verlauf zeigen „Fortsetzen“ auch ohne lokalen Prozentwert; die Detailseite setzt anhand des Trakt-Stands bei der nächsten offenen Folge an.
- Episoden-Fortschrittsschlüssel normalisieren Staffel- und Folgennummern, damit Trakt-Gesehen-Markierungen mit den Folgen aus den Portalen übereinstimmen.
- Die Serienübersicht setzt den Titel mit der höchsten verfügbaren Popularität in die große Startfläche und ergänzt ein Poster-Regal für Serien mit neuen Folgen.

## 1.0.36

- Große VOD-Kataloggruppen werden im Hintergrund berechnet, damit die erste App-Ansicht nicht auf der UI-Schleife warten muss.
- Fehler beim Aktivieren oder Aktualisieren einer Portalquelle werden abgefangen und protokolliert, statt die App zu beenden.
- Diagnoseberichte lassen sich auch direkt als Datei exportieren; eine Ordnerauswahl ist nicht mehr erforderlich.
- Der Diagnoseverlauf vermerkt den Start und Abschluss von Bibliothekswiederherstellung und Portalaktualisierung, ohne Portaladressen oder Inhalte zu protokollieren.

## 1.0.35

- Film- und Serienkataloge erhalten eine Streaming-Startseite mit Titelbereichen und horizontalen Posterreihen; der Live-Programmführer behält sein eigenes EPG-Raster.
- Vollbildsteuerung startet mit Fokus auf Play/Pause. Live-TV zeigt nur verfügbare Aktionen und macht Stopp per Fernbedienung erreichbar; VOD spult mit Links/Rechts in 10-Sekunden-Schritten.
- Portalstatus wird gespeichert. Nichterreichbare Quellen lassen sich deaktivieren; optional werden sie automatisch deaktiviert und aus Suche, Zusammenführung und Wiedergabe ausgeschlossen.
- Portalaktualisierungen melden geladene und nicht erreichbare Quellen. Die Quelleinstellung bietet Aktivieren/Deaktivieren und die automatische Behandlung.
- MAC-Adressen lassen sich über Präfixvorgaben und einzelne Hex-Zeichen eingeben; Portaladressen können mit HTTP/HTTPS-Vorgabe oder vollständig manuell bearbeitet werden.
- Trakt-Episoden werden auch dann den lokalen Episoden zugeordnet, wenn das Portal keine externe Serien-ID liefert, sofern Titel und Jahr eindeutig passen.

## 1.0.34

- Die Wiederherstellung und Zusammenführung großer Live-Senderlisten läuft im Hintergrund, damit Start und Fernbedienungsbedienung währenddessen reaktionsfähig bleiben.
- Der Schnellstart nutzt gespeicherte Senderdaten unabhängig von der Quellenwiederherstellung. Direkte Stream-URLs benötigen dabei keinen zusätzlichen Portal-Handshake.

## 1.0.33

- Die Wiederherstellung des Serienfortschritts wählt bei mehreren alten Speicherständen nur dann eine Folge aus, wenn deren Zeitstempel eindeutig ist. Ohne eindeutigen Stand wird kein falscher Fortsetzungsplatz geraten.

## 1.0.32

- Bei verbundener Trakt-Sitzung kommen Episodenstand und bekannte nächste Ausstrahlung aus Trakt; ohne Trakt gilt TMDB, andernfalls TVmaze. Das nächste bekannte Datum erscheint in den Seriendetails.
- Trakt-Titelbeschreibungen und Bewertungen werden auf Detailseiten verwendet; ohne eindeutigen Trakt-Treffer bleibt die Portalbeschreibung erhalten.
- Serien-Fortsetzen berücksichtigt Trakt-Fortschritt: Nach einer abgeschlossenen Folge wird die nächste verfügbare, noch nicht abgeschlossene Folge angeboten; angefangene Folgen behalten ihren Wiedergabestand.
- Zurück aus Serien-Details öffnet wieder den vorherigen Verlauf oder die Merkliste. Ein Folgenwechsel hält den Vollbildplayer geöffnet; nach der letzten Folge oder bei Stopp kehrt die App zur Serienansicht zurück.
- Der automatische Trakt-Abgleich beginnt erst nach dem Anzeigen des lokalen Startzustands. Der globale Ladehinweis blockiert die Navigation nicht.
- Die Diagnoseordner-Auswahl startet ohne wiederverwendete Provider-URI und fängt nicht verfügbare SAF-Dateiauswahl ab, statt die App zu beenden.

## 1.0.31

- Die Referenzansichten für Live-TV und Programmführer werden mit einer gemeinsamen dunklen Petrolpalette, einheitlichen Fokus-/Hover-Rahmen und konsistenten abgerundeten Schaltflächen angenähert. Der Fokus bleibt türkis; laufendes Programm und Live-Zeitmarke verwenden einen warmen Akzent.
- Trakt-Verläufe für Filme und Serien werden auf die zehn zuletzt gesehenen Titel begrenzt. Nicht zu Portalquellen passende Einträge erscheinen nicht im Verlauf; fehlende Treffer werden beim Synchronisieren mit derselben Portal-Suche wie in der Suche aufgelöst.

## 1.0.30

- Beim Trakt-Abgleich werden umfangreiche lokale Titelzuordnungen auf einem Hintergrund-Dispatcher berechnet. Dadurch bleibt die Oberfläche während des Imports reaktionsfähig und der Fortschrittsstatus kann weiter aktualisiert werden.
- Die Trakt-Synchronisierung blockiert die Navigation nicht mehr; Ladefortschritt und aktueller Arbeitsschritt bleiben sichtbar.
- Die Metadateneinstellungen zeigen die aktive Quelle für Folgeninformationen an. TVmaze wird automatisch verwendet, wenn kein TMDB-Zugang eingerichtet ist.

## 1.0.29

- Diagnoseberichte koennen in einen vom Nutzer gewaehlten Ordner exportiert werden; Zugangsdaten, Portal-URLs und Fehlermeldungstexte werden ausgelassen.
- Trakt-Synchronisierung zeigt den aktuellen Arbeitsschritt, bleibt waehrenddessen bedienbar und importiert Gesehen-Status aus der kompakten Serienuebersicht statt die komplette Wiedergabehistorie seitenweise abzurufen.
- Trakt-Antworten werden einschliesslich JSON-Auswertung im Hintergrund verarbeitet; der Fortschritt wird an die Oberflaeche zurueckgemeldet.
- Trakt-Verlauf wird gebuendelt verarbeitet, Zuordnungen pro Titel zwischengespeichert und Episodenpruefungen werden gestaffelt.
- Gleichzeitige Portalabfragen beim Laden von Serien sind begrenzt.

## 1.0.28

- Trakt-Verlauf, einzelne gesehene Folgen, Merkliste und pausierte Wiedergabestände werden beim Verknüpfen und über „Trakt-Verlauf und Merkliste synchronisieren“ abgeglichen.
- Filme und Folgen übertragen beim Start, Pausieren und Stoppen ihren Wiedergabestand an Trakt; nach dem Stoppen erscheint eine Bestätigung.
- Im Live-TV-Informationsfeld sind nicht bedienbare Schaltflächen vom D-Pad-Fokus ausgeschlossen; die Fokusgruppe macht die Stopp-Aktion erreichbar.

## 1.0.27

- Trakt-Gerätecode bleibt während der normalen HTTP-400-Warteantwort sichtbar; zusätzlich werden Trakts dokumentierte Statuscodes für Warten, Drosselung, Ablauf und Ablehnung behandelt.

## 1.0.26

- Trakt-Verbindung startet ohne manuelle Client-ID-Eingabe; Gerätecode-QR berücksichtigt auch `auth.trakt.tv` und kann den Code direkt auf der Aktivierungsseite einsetzen.

## 1.0.25

- Im Live-Programmführer erscheint während der Wiedergabe eine fokussierbare Stopp-Schaltfläche.

## 1.0.24

- Absturz beim Öffnen der Einstellungen behoben, der durch eine ungültige Auswahlansicht ausgelöst wurde.

## 1.0.23

- Trakt-Konto über Bestätigungscode und QR-Code verbinden; Merkliste und Gesehen-Status mit lokal verfügbaren Filmen und Serien synchronisieren.
- Programmführer nach App-Neustart in der zuletzt verwendeten Kategorie des zuletzt gesehenen Senders öffnen.

## 1.0.22

- Der zuletzt gespielte Sender kann aus der verschlüsselten Schnellstart-Momentaufnahme starten, während die große Portalbibliothek im Hintergrund wiederhergestellt wird.
- EPG-Daten aus dem lokalen Cache stehen zuerst bereit; Anbieter- und XMLTV-Abfragen laufen begrenzt parallel.
- Beim App-Start werden zuerst der aktuelle und angeheftete Sender aktualisiert; weitere Programmzeilen laden ihr EPG beim Anzeigen nach.
- Nach dem Zurückkehren aus einem Einstellungsbereich erhält dieser Bereich wieder den Fernbedienungsfokus.

## 1.0.21

- Fernbedienungseingaben für Intro- und Folgenhinweise werden beim Verlassen des Vollbildplayers freigegeben, damit die Navigation in Menüs und Folgenlisten wieder funktioniert.
- Hauptmenüeinträge haben eine feste Hoch-/Runter-Fokusreihenfolge; Wiederholen der Links-/Rechts-Taste bewegt die Seek-Leiste weiter.
- Die Seek-Leiste markiert bei Fokus nur noch den Positionspunkt.
- Intro-Erkennung liest echte Videobilder auch aus Nicht-HLS-Streams und speichert Vergleichsbilder lokal für spätere Folgen.
- Die Oberflächenerkennung prüft außerdem den Abspann auf eine passende Sprungmarke.

## 1.0.20

- Fernbedienungsfokus im Folgenhinweis bleibt auf den beiden Aktionen; Links/Rechts wählen nur „Nächste Folge“ oder „Wiedergabe stoppen“ und OK bestätigt.
- Die Fortschrittsleiste ist im Vollbild per Fernbedienung fokussierbar; Links/Rechts spulen dort in 10-Sekunden-Schritten.

## 1.0.19

- Die Folgen-Aktionsfenster fangen Fernbedienungstasten direkt am Player ab; Links/Rechts wechseln nur zwischen den Aktionen und OK bestätigt die Auswahl.

## 1.0.18

- Der Vollbild-Ladeindikator erscheint nur bei anhaltendem Puffern während einer bereits laufenden Wiedergabe.
- Links führt aus einer geöffneten Film- oder Serienkategorie zurück zur Kategorienliste.
- Fernbedienungsaktionen für Play/Pause, vorherige/nächste Folge, Stopp und Intro-/Folgenhinweise erhalten eindeutigen Fokus und sichtbare Markierung.

## 1.0.17

- Neues StreamWatch-App-Icon auch für Fire TV und aktualisiertes Android-TV-Banner.
- Wiederholte längere Pufferstopps wechseln zur nächsten Streamvariante; im Vollbild wird der Ladevorgang angezeigt.
- Folgen- und „Schaust du noch?“-Auswahl per Fernbedienung fokussierbar, ohne die Serienliste versehentlich zu öffnen.
- Folgenliste im Serien-Vollbild zeigt Folgenummern und blendet sich nach der eingestellten Zeit aus.
- Weitere vom Stalker-Portal gelieferte Ablaufdatumsformate werden erkannt.

## 1.0.16

- Portaladressen und MAC-Adressen lassen sich zwischen Geräten exportieren und importieren.
- Fire-TV-Launcher-Fallback auf das StreamWatch-Symbol umgestellt.

## 1.0.15

- Seriensteuerung im Vollbild mit vorheriger und nächster Folge sowie Stopp per Fernbedienung.
- Intro- und Outro-Aktionen unten rechts angeordnet.

- Neuer App-Name StreamWatch, adaptives Launcher-Icon und passendes Android-TV-Banner.
- Fernbedienungsfokus auf dem ersten Film, der primären Serienaktion oder dem zuletzt gesehenen Live-Sender.
- Lesbarere Programmbeschreibung mit eigener Spalte neben dem EPG auf breiten Bildschirmen.
- Vollbild-Steuerung mit Play/Pause-Fokus, automatischem Ausblenden und eigener Zurück-Aktion.
- Schnellstart des letzten Live-Senders aus einer verschlüsselten Momentaufnahme.
- Fernbedienungsfokus für Intro und nächste Folge, gespeicherte Intro-Erkennung und optionale Abfrage „Schaust du noch?“.
- Verschiebbare Kategorien, EPG-Beschreibung passend zur markierten Sendung und einstellbare Hauptmenü-Symbole.
- Weitere Formate für Portal-Ablaufdaten und eine Über-Seite mit Version und Versionsdatum.
- Live-Vollbild mit Senderwechsel per Hoch/Runter und Wischgeste. Die Belegung ist anpassbar.
- Serien-Vollbild mit direktem Zugriff auf Folgen, Staffeln und Hauptmenü über die linke Pfeiltaste.
- Intro-Erkennung auch in der kleinen Playeransicht. „Intro überspringen“ erscheint als anwählbare Schaltfläche. Automatisches Überspringen bleibt optional und standardmäßig ausgeschaltet.

## 1.0.14

- Bedienung, Wiedergabe und Katalognavigation verbessert.

## 1.0.13

- Links öffnet aus der Senderspalte oder Vollbild-Senderliste zuerst die Kategorien und danach das Hauptmenü.
- Vollbild-Senderliste mit laufenden Sendungen, Fortschritt und optionalem Tagesplan.
- Einstellbare Größe des Programmführers sowie getrennte Darstellungs- und Einstellungsseiten.
- Lokaler EPG-Cache beim Start mit Hintergrundaktualisierung.
- Originale Portalkategorien im Einzelportalmodus und optionale Gruppierung von Sendervarianten je Portal.

## 1.0.12

- Senderliste nur im Live-Vollbild öffnen. Links führt aus Film- und Seriendetails zurück in den Katalog.
- Langes Zurück holt die laufende Wiedergabe ins Vollbild. Beim Verlassen bleiben Staffel und Serienansicht erhalten, im Programmführer erhält der laufende Sender den Fokus.

## 1.0.11

- Programmführer per Fernbedienung in der Senderspalte starten und mit Rechts und Links durch die Zeitleiste navigieren.
- Film- und Seriendetails mit Zurück schließen. Die App lässt sich über zweimal Zurück im Hauptmenü beenden.

## 1.0.10

- Vereinfachte Navigation in Filme und Serien mit Merkliste und Verlauf unten in der Seitenleiste.
- Suchbuttons zeigen die Trefferzahlen automatisch, sobald der jeweilige Bereich fertig geladen ist.

## 1.0.9

- App-Updates in den Einstellungen mit optionaler Prüfung beim Start.
- Versionshinweise, APK-Prüfung und Übergabe an den Android-Paketinstaller.

## 1.0.8

- Vollbild mit einmal Zurück verlassen, Tasten und Gesten belegen und Vorschau für Filme und Serien einstellen.
- Gleichnamige Serienfassungen bei der Auswahl und Wiedergabe getrennt halten.
- Ablaufdatum bei Stalker-Quellen anzeigen, sofern das Portal es liefert.
