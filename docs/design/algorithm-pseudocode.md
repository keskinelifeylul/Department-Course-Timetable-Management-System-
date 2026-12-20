# Otomatik Ders Programı Zamanlama Algoritması — Pseudocode ve Açıklama

Bu doküman, **Department Course Timetable Management System (V3)** projesindeki otomatik ders programı oluşturma (`Scheduler`), kısıt denetleme (`ConstraintChecker`) ve manuel değişiklik (`ConsoleMenu`) algoritmalarını **pseudocode (sözde kod)** ile adım adım açıklar.

---

## 1. Genel Yaklaşım (Greedy / Açgözlü Algoritma)

Sistem, ders oturumlarını (teori `-T` ve laboratuvar `-L`) **geri izleme (backtracking) yapmadan**, öncelik sırasına göre ilk geçerli zaman dilimi ve en küçük uygun kapasiteli dersliğe yerleştiren bir **açgözlü (greedy)** algoritma kullanır:

1. **Ön Hazırlık (`Course.createSessions`)**: Her ders, saat sayısı `> 0` olmak koşuluyla en fazla iki kesintisiz blok oturuma bölünür (`-T` teori, `-L` laboratuvar).
2. **Aşama 1 — Sabit Saatli Oturumlar (`scheduleFixedSessions`)**: Zorunlu (`MANDATORY`) `FIXED_TIME` talebi olan oturumlar diğer tüm oturumlardan önce ve **yalnızca istenen gün/saatte** denenir.
3. **Aşama 2 — Kalan Oturumların Sıralanması (`sortSessions`)**: Kalan oturumlar önce **öğrenci sayısına (büyükten küçüğe)**, aynı ders içinde **teori önce (`-T` → `-L`)**, sonra **süreye (uzun blok önce)** göre sıralanır.
4. **Aday Zaman ve Derslik Seçimi (`buildCandidateSlots`, `getSuitableRoomsSorted`)**:
   - Zaman dilimleri `Pazartesi–Cuma`, `09:00–17:00` aralığında **tercih öncelikli katmanlara (Tier 0–3)** ayrılarak denenir.
   - Derslikler gerekli tipte (`CLASSROOM` / `LABORATORY`) ve `kapasite >= öğrenci` olacak şekilde **en küçük kapasiteden en büyüğe** sıralanır.
5. **Kısıt Denetimi (`checkHard`, `checkSoft`)**: Her `(oturum, zaman, derslik)` üçlüsü için `HC-01`–`HC-09` zorunlu kısıtları kontrol edilir. İlk ihlalsiz kombinasyonda atama yapılır ve `SC-01`–`SC-03` esnek kısıt uyarıları kaydedilir.

---

## 2. Ana Zamanlama Algoritması (`Scheduler.generateTimetable`)

```text
ALGORITHM GenerateTimetable(timetable, rooms, requests, checker):
    timetable.clearAssignments()
    log.clear()

    // AŞAMA 1: Zorunlu sabit saatli (FIXED_TIME) talepleri işle
    ScheduleFixedSessions(timetable, rooms, requests, checker)

    // AŞAMA 2: Kalan oturumları öncelik sırasına göre sırala ve yerleştir
    orderedSessions <- SortSessions(timetable.getSessions())
    FOR EACH session IN orderedSessions DO
        IF session.isScheduled() OR session.getProblemType() != NULL THEN
            CONTINUE
        END IF
        ScheduleSession(session, rooms, requests, checker)
    END FOR

    PRINT özet (toplam oturum, yerleşen, yerleşemeyen, uyarı sayısı)
END ALGORITHM
```

---

## 3. Aşama 1: Sabit Saatli Oturumların Yerleştirilmesi (`Scheduler.scheduleFixedSessions`)

Zorunlu `FIXED_TIME` talebi olan bir oturum **asla başka bir saate kaydırılmaz** (`HC-08`, `FR-14`). İstenen saatte uygun bir derslik bulunamazsa veya herhangi bir zorunlu kısıt ihlal edilirse oturum yerleşmemiş (`UNSCHEDULED`) olarak işaretlenir.

```text
ALGORITHM ScheduleFixedSessions(timetable, rooms, requests, checker):
    FOR EACH req IN requests DO
        IF req.isMandatory() AND req.getType() == FIXED_TIME THEN
            FOR EACH session IN timetable.getSessions() DO
                IF req.appliesTo(session) AND NOT session.isScheduled()
                   AND session.getProblemType() == NULL THEN

                    fixedSlot <- req.getSlot()
                    specificRoomReq <- FindRequest(session, SPECIFIC_ROOM, mandatoryOnly=TRUE)

                    // Özel oda talebi yoksa genel olarak uygun oda var mı kontrol et
                    IF specificRoomReq == NULL AND NOT HasSuitableRoom(session, rooms) THEN
                        session.markUnscheduled(NO_ROOM, "HC-05: uygun kapasitede oda yok")
                        log.add("[FAIL] " + session.getName() + " HC-05 ...")
                        CONTINUE
                    END IF

                    // Yalnızca istenen saatte uygun oda ara
                    assignedRoom <- FindRoom(session, fixedSlot, rooms, requests, checker)
                    IF assignedRoom != NULL THEN
                        session.assign(fixedSlot, assignedRoom)
                        log.add("[OK] " + session.getName() + " -> " + fixedSlot + ", " + assignedRoom + " (fixed by request)")
                        RecordSoftWarnings(session, fixedSlot, assignedRoom, checker)
                    ELSE
                        IF specificRoomReq == NULL AND lastFailureOnlyRoomBusy THEN
                            problemType <- NO_ROOM
                        ELSE
                            problemType <- CONSTRAINT
                        END IF
                        session.markUnscheduled(problemType, "Fixed time " + fixedSlot + " violates " + lastFailureReason)
                        log.add("[FAIL] " + session.getName() + " ...")
                    END IF
                END IF
            END FOR
        END IF
    END FOR
END ALGORITHM
```

---

## 4. Aşama 2: Oturum Sıralama (`Scheduler.sortSessions`)

Büyük sınıflı ve uzun oturumların yer bulması daha zor olduğu için önce onlar yerleştirilir; aynı dersin teorisi her zaman laboratuvarından önce işlenir.

```text
FUNCTION SortSessions(sessions):
    sorted <- COPY(sessions)
    SORT sorted USING CompareSessions(a, b):
        1. Öğrenci sayısına göre azalan sırala (b.students - a.students)
        2. Aynı ders ise THEORY oturumunu LAB oturumundan önce koy
        3. Oturum süresine göre azalan sırala (b.hours - a.hours)
        4. Farklı derslerde eşitlik varsa THEORY önce gelsin
        5. Eşitlik sürerse oturum adına göre alfabetik sırala (A -> Z)
    RETURN sorted
END FUNCTION
```

---

## 5. Tekil Oturum Yerleştirme (`Scheduler.scheduleSession`)

```text
ALGORITHM ScheduleSession(session, rooms, requests, checker):
    mandatorySpecificRoom <- FindRequest(session, SPECIFIC_ROOM, mandatoryOnly=TRUE)

    // 1. Ön oda uygunluğu kontrolü (gereksiz saat aramasını önler)
    IF mandatorySpecificRoom != NULL THEN
        requestedRoom <- FindRoomById(mandatorySpecificRoom.getRoomId(), rooms)
        IF requestedRoom == NULL OR NOT requestedRoom.isSuitableFor(session) THEN
            session.markUnscheduled(CONSTRAINT, "SPECIFIC_ROOM uygun tip/kapasitede değil")
            log.add("[FAIL] " + session.getName() + " ...")
            RETURN FALSE
        END IF
    ELSE IF NOT HasSuitableRoom(session, rooms) THEN
        session.markUnscheduled(NO_ROOM, "HC-05: uygun kapasitede oda yok")
        log.add("[FAIL] " + session.getName() + " ...")
        RETURN FALSE
    END IF

    // 2. Tercih sırasına göre aday zaman dilimlerini oluştur
    candidateSlots <- BuildCandidateSlots(session, requests)
    totalRejected <- 0
    allFailuresRoomOnly <- TRUE
    lastReason <- NULL

    // 3. Her aday zaman diliminde uygun derslik ara
    FOR EACH slot IN candidateSlots DO
        assignedRoom <- FindRoom(session, slot, rooms, requests, checker)
        totalRejected <- totalRejected + lastRejectedCount

        IF assignedRoom != NULL THEN
            session.assign(slot, assignedRoom)
            log.add("[OK] " + session.getName() + " -> " + slot + ", " + assignedRoom
                    + " (reddedilen deneme: " + totalRejected + ")")
            RecordSoftWarnings(session, slot, assignedRoom, checker)
            RETURN TRUE
        END IF

        IF lastFailureReason != NULL THEN
            lastReason <- lastFailureReason
        END IF
        IF NOT lastFailureOnlyRoomBusy THEN
            allFailuresRoomOnly <- FALSE
        END IF
    END FOR

    // 4. Hiçbir saat-oda kombinasyonu uymadıysa yerleşememe nedenini sınıflandır
    IF mandatorySpecificRoom != NULL THEN
        session.markUnscheduled(CONSTRAINT, "SPECIFIC_ROOM tüm boş saatlerde dolu/müsait değil")
    ELSE IF allFailuresRoomOnly THEN
        session.markUnscheduled(NO_ROOM, "HC-02/HC-09: tüm uygun odalar dolu veya müsait değil")
    ELSE
        session.markUnscheduled(CONSTRAINT, lastReason)
    END IF
    log.add("[FAIL] " + session.getName() + " ...")
    RETURN FALSE
END ALGORITHM
```

---

## 6. Aday Zaman Dilimi Katmanları (`Scheduler.buildCandidateSlots`)

Esnek kısıtların (`SC-01`, `SC-02`) mümkün olduğunca uyarısız sağlanması için tüm geçerli çalışma saatleri (`Pzt–Cum`, `09:00` .. `17:00 - süre`) dört öncelik katmanına ayrılır:

```text
FUNCTION BuildCandidateSlots(session, requests):
    tier0, tier1, tier2, tier3 <- boş listeler

    // Tier 0: PREFERRED (tercih edilen) FIXED_TIME talebi varsa en başa ekle
    prefFixed <- FindPreferredRequest(session, FIXED_TIME)
    IF prefFixed != NULL AND prefFixed.getSlot().isWithinWorkingHours() THEN
        tier0.add(prefFixed.getSlot())
    END IF

    // Laboratuvar oturumu için teoriden sonra gelme kontrolünü hazırla
    enforceTheoryBeforeLab <- (session.type == LAB)
                              AND NOT HasLabBeforeTheoryRequest(session.course)
    theorySlot <- session.course'un yerleşmiş THEORY oturumunun zamanı (varsa)

    FOR day = 0 (Mon) TO 4 (Fri) DO
        FOR startHour = 9 TO (17 - session.hours) DO
            slot <- TimeSlot(day, startHour, session.hours)
            IF slot IN tier0 THEN CONTINUE

            prefersTime      <- session.instructor.prefers(slot)
            avoidsPrefUnavail <- NOT IsOnPreferredUnavailableDay(session, slot)
            afterTheory      <- (theorySlot == NULL) OR IsAfterTheory(slot, theorySlot)

            IF prefersTime AND avoidsPrefUnavail AND afterTheory THEN
                tier1.add(slot)      // Tüm yumuşak tercihleri sağlayan saatler
            ELSE IF afterTheory AND avoidsPrefUnavail THEN
                tier2.add(slot)      // Teori-lab sırası ve gün tercihini sağlayan saatler
            ELSE
                tier3.add(slot)      // Diğer tüm geçerli çalışma saatleri
            END IF
        END FOR
    END FOR

    RETURN tier0 + tier1 + tier2 + tier3
END FUNCTION
```

---

## 7. Derslik Seçimi (`Scheduler.findRoom` & `getSuitableRoomsSorted`)

```text
FUNCTION GetSuitableRoomsSorted(session, rooms, requests):
    mandatorySpecific <- FindRequest(session, SPECIFIC_ROOM, mandatoryOnly=TRUE)
    IF mandatorySpecific != NULL THEN
        // Zorunlu özel oda talebinde yalnızca o oda denenir
        RETURN [ FindRoomById(mandatorySpecific.getRoomId(), rooms) ]
    END IF

    // Gerekli tipte ve yeterli kapasitedeki odaları al, en küçük kapasiteden sırala
    suitable <- { r IN rooms | r.isSuitableFor(session) }
    SORT suitable BY capacity ASC, roomId ASC

    // Tercih edilen (PREFERRED) oda varsa listenin en başına taşı
    prefRoom <- FindPreferredRequest(session, SPECIFIC_ROOM)
    IF prefRoom != NULL AND prefRoom.roomId IN suitable THEN
        MOVE prefRoom TO index 0 OF suitable
    END IF

    RETURN suitable
END FUNCTION

FUNCTION FindRoom(session, slot, rooms, requests, checker):
    lastRejectedCount <- 0
    lastFailureReason <- NULL
    lastFailureOnlyRoomBusy <- TRUE

    FOR EACH room IN GetSuitableRoomsSorted(session, rooms, requests) DO
        violations <- checker.checkHard(session, slot, room)
        IF violations IS EMPTY THEN
            RETURN room
        END IF

        lastRejectedCount <- lastRejectedCount + 1
        lastFailureReason <- violations[0]
        FOR EACH v IN violations DO
            IF v does NOT start with "HC-02" AND v does NOT start with "HC-09" THEN
                lastFailureOnlyRoomBusy <- FALSE
            END IF
        END FOR
    END FOR

    RETURN NULL
END FUNCTION
```

---

## 8. Zorunlu ve Esnek Kısıt Denetimi (`ConstraintChecker`)

### 8.1 Zorunlu Kısıtlar (`checkHard` — `HC-01` .. `HC-09`)

Zorunlu kısıtlardan **herhangi biri** ihlal edilirse yerleştirme kesinlikle reddedilir.

```text
FUNCTION CheckHard(session, slot, room):
    violations <- boş liste

    // HC-04: Çalışma saatleri (Pzt-Cum, 09:00-17:00)
    IF NOT slot.isWithinWorkingHours() THEN
        violations.add("HC-04 Working hours ...")

    // HC-06 & HC-05: Oda tipi ve kapasitesi
    IF room.type != session.requiredRoomType THEN
        violations.add("HC-06 Room type ...")
    IF room.capacity < session.course.students THEN
        violations.add("HC-05 Room capacity ...")

    // HC-01, HC-02, HC-03: Çakışma kontrolleri (yerleşmiş diğer oturumlarla)
    FOR EACH other IN timetable.getScheduled() WHERE other != session DO
        IF other.slot.overlaps(slot) THEN
            IF other.instructor == session.instructor THEN
                violations.add("HC-01 Instructor conflict ...")
            IF other.room == room THEN
                violations.add("HC-02 Room conflict ...")
            IF other.year == session.year THEN
                violations.add("HC-03 Year-group conflict ...")
        END IF
    END FOR

    // HC-07: Öğretim elemanı müsaitliği (instructors.txt + UNAVAILABLE_DAY)
    IF NOT session.instructor.isAvailable(slot) THEN
        violations.add("HC-07 Instructor availability ...")

    // HC-08: Zorunlu FIXED_TIME ve SPECIFIC_ROOM talepleri
    IF session has mandatory FIXED_TIME req AND req.slot != slot THEN
        violations.add("HC-08 Fixed time ...")
    IF session has mandatory SPECIFIC_ROOM req AND req.roomId != room.roomId THEN
        violations.add("HC-08 Specific room ...")

    // HC-09: Derslik müsaitliği (rooms.csv)
    IF NOT room.isAvailable(slot) THEN
        violations.add("HC-09 Room availability ...")

    RETURN violations
END FUNCTION
```

### 8.2 Esnek Kısıtlar (`checkSoft` — `SC-01` .. `SC-03`)

Esnek kısıt ihlali atamayı engellemez; uyarı listesine `[WARN]` olarak eklenir.

```text
FUNCTION CheckSoft(session, slot):
    warnings <- boş liste

    // SC-01: Teori laboratuvardan önce (LAB_BEFORE_THEORY talebi yoksa)
    IF NOT HasLabBeforeTheoryRequest(session.course) THEN
        IF session is LAB AND course's THEORY is scheduled AND slot < theory.slot THEN
            warnings.add("SC-01 ...")
        IF session is THEORY AND course's LAB is scheduled AND lab.slot < slot THEN
            warnings.add("SC-01 ...")
    END IF

    // SC-02: Öğretim elemanı zaman tercihi (MORNING <= 13:00, AFTERNOON >= 13:00)
    IF NOT session.instructor.prefers(slot) THEN
        warnings.add("SC-02 ...")
    END IF

    // SC-02: Tercihli (PREFERRED) FIXED_TIME / UNAVAILABLE_DAY / SPECIFIC_ROOM talepleri
    IF preferred request applies to session AND NOT satisfied THEN
        warnings.add("SC-02 ...")
    END IF

    // SC-03: Aynı sınıfın (year group) aynı gündeki oturumları arasındaki boşluk
    daySlots <- { slot } U { other.slot | other in same year & same day }
    SORT daySlots BY startHour ASC
    FOR EACH adjacent pair (prev, next) IN daySlots DO
        IF next.startHour > prev.endHour AND (prev == slot OR next == slot) THEN
            gap <- next.startHour - prev.endHour
            warnings.add("SC-03 Year " + year + " will have a " + gap + "-hour gap ...")
        END IF
    END FOR

    RETURN warnings
END FUNCTION
```

---

## 9. Manuel Değişiklik ve Kaldırma Algoritması (`ConsoleMenu.modifyAssignment`)

Koordinatörün yaptığı manuel değişiklikler de otomatik zamanlama ile **aynı `ConstraintChecker` kurallarından** geçer (`FR-21`, `FR-22`, `FR-23`):

```text
ALGORITHM ModifyAssignment(timetable, rooms, requests):
    session <- Kullanıcıdan seçilen oturum
    action  <- Kullanıcıdan işlem seçimi (1: Taşı/Ata, 2: Atamayı Kaldır)

    IF action == KALDIR THEN
        session.markUnscheduled(CONSTRAINT, "Assignment removed manually by coordinator")
        RefreshTimetableWarnings(timetable, checker)
        RETURN
    END IF

    (day, startHour, room) <- Kullanıcıdan yeni gün, başlangıç saati ve derslik al
    newSlot <- TimeSlot(day, startHour, session.hours)

    hardViolations <- checker.checkHard(session, newSlot, room)
    IF hardViolations IS NOT EMPTY THEN
        PRINT "Change rejected" ve tüm [X] HC-xx ihlalleri
        RETURN
    END IF

    softWarnings <- checker.checkSoft(session, newSlot) + checker.checkPreferredRoom(session, room)
    IF softWarnings IS NOT EMPTY THEN
        PRINT tüm [!] SC-xx uyarıları
        ASK "Apply the change anyway? (y/n)"
        IF yanıt != "y" THEN
            RETURN
        END IF
    END IF

    session.assign(newSlot, room)
    RefreshTimetableWarnings(timetable, checker)
END ALGORITHM
```

---

## 10. Örnek Veri (`data/`) Üzerinde Adım Adım Çalışma İzlemesi

| Sıra | Aşama | Oturum | Öğrenci / Süre | Sonuç | Açıklama |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Sabit Saat | `SENG301-T` | 45 / 3h | `[OK] Wed 13:00-16:00, A101` | Zorunlu `FIXED_TIME` talebi karşılandı |
| 2 | Sabit Saat | `SENG305-T` | 40 / 3h | `[FAIL] CONSTRAINT` | İstenen `Fri 09-12` saatinde `HC-07` (Dr. Sahin Cuma müsait değil) |
| 3 | Normal | `SENG101-T` | 70 / 3h | `[OK] Mon 09:00-12:00, A101` | En büyük sınıf ilk sırada yerleşti |
| 4 | Normal | `SENG101-L` | 70 / 2h | `[FAIL] NO ROOM` | `HC-05`: Kapasitesi `>= 70` olan laboratuvar yok (maks. 50) |
| 5 | Normal | `SENG201-T` | 55 / 3h | `[OK] Mon 12:00-15:00, A101` | `Mon 09-12` Dr. Demir müsait değil (`HC-07`) + `A101` dolu (`HC-02`) → `12:00`'ye yerleşti |
| 6 | Normal | `SENG201-L` | 55 / 2h | `[FAIL] NO ROOM` | `HC-05`: Kapasitesi `>= 55` olan laboratuvar yok |
| 7 | Normal | `SENG203-T` | 38 / 3h | `[OK] Tue 09:00-12:00, A102` | Pazartesi Dr. Kaya / Year 2 çakışmaları nedeniyle Salı `A102` (kap. 40) seçildi |
| 8 | Normal | `SENG203-L` | 38 / 2h | `[OK] Mon 15:00-17:00, B202` | `LAB_BEFORE_THEORY` talebi olduğu için `SC-01` 
























































































































































































































































































































uyarısı üretmeden yerleşti |
| 9 | Normal | `SENG401-T` | 30 / 2h | `[OK] Mon 09:00-11:00, A102` | Dr. Aksoy `MORNING` tercihine uyarak yerleşti |
| 10 | Normal | `SENG401-L` | 30 / 2h | `[OK] Mon 11:00-13:00, B202` | Zorunlu `SPECIFIC_ROOM B202`, `MORNING` ve teoriden sonra şartlarını birlikte sağladı |

**Özet:** 10 oturum → **7 yerleşti**, **3 yerleşemedi** (2 `NO ROOM`, 1 `CONSTRAINT`), **0 esnek kısıt uyarısı**.

---

## 11. Zaman Karmaşıklığı ve Sınırlılıklar

- **Zaman Karmaşıklığı:** Oturum sayısı $N$, haftalık aday zaman dilimi sayısı $T \le 40$ (5 gün × 8 saat), derslik sayısı $R$ olmak üzere:
  - Her `(oturum, saat, oda)` kontrolü yerleşmiş oturumlar üzerinde tarama yapar: $O(N)$.
  - Toplam en kötü durum karmaşıklığı: $O(N^2 \cdot T \cdot R)$ (örnek veri ve bölüm ölçeğindeki veri setlerinde milisaniyeler içinde tamamlanır, `NFR-03` < 5 sn).
- **Bilinen Sınırlılık:** Algoritma açgözlüdür (backtracking yapmaz); erken yerleştirilen bir oturum sonradan gelen bir oturumun yer bulmasını zorlaştırabilir. Bu durumda koordinatör Seçenek 6 üzerinden manuel düzenleme yapabilir.
