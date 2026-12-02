# CCNA Trainer (Android)

Εφαρμογή Android για προετοιμασία στην εξέταση **Cisco CCNA 200-301**.

## Λειτουργίες
- **Θεωρία σε κάρτες**: 6 ενότητες με το βάρος τους στην εξέταση, θέματα και κάρτες που αλλάζουν με swipe, παραδείγματα IOS και tips.
- **Τεστ αξιολόγησης**: τεστ ανά ενότητα, γρήγορο τυχαίο τεστ, επανάληψη λαθών, με εξηγήσεις σε κάθε ερώτηση.
- **Προσομοίωση εξέτασης**: 60 ερωτήσεις σε 75 λεπτά, με κατανομή ανά ενότητα όπως στην εξέταση, αποτελέσματα ανά ενότητα και ιστορικό.
- **Εργαστήρια CLI**: προσομοιωμένο τερματικό IOS με ρεαλιστικά prompts. Δέχεται συντομογραφίες (`conf t`, `int g0/0`, `sh ip int br`) και έχει υπόδειξη και λύση σε κάθε βήμα.
- **Labs «βρες τη βλάβη»**: troubleshooting σενάρια (DHCP relay, OSPF timers, native VLAN, duplex, στατική διαδρομή) με προσομοιωμένα `show` outputs.
- **Έκδοση εξέτασης v1.1 / v2.0**: επιλογή από την αρχική οθόνη. Η θεωρία, τα τεστ, τα εργαστήρια και η προσομοίωση ακολουθούν την ύλη και τα βάρη της έκδοσης. Προεπιλογή: v1.1 έως 2/2/2027, v2.0 μετά.
- **Πρόοδος**: αποθηκεύεται στη συσκευή (θέματα, εργαστήρια, βαθμολογίες).

## Περιεχόμενο
Το περιεχόμενο βρίσκεται στον φάκελο `content/` (JSON) και ακολουθεί τα επίσημα exam topics της Cisco για το CCNA 200-301 v1.1 και v2.0.

**v1.1** (εξετάσεις έως 2/2/2027): Network Fundamentals 20%, Network Access 20%, IP Connectivity 25%, IP Services 10%, Security Fundamentals 15%, Automation & Programmability 10%. Οι κατηγορίες στο `content/theory/` ακολουθούν αυτή τη δομή.

**v2.0** (εξετάσεις από 3/2/2027): Network Infrastructure and Connectivity 25%, Switching and Network Access 25%, IP Routing 20%, Network Services and Security 20%, AI and Network Operations and Management 10%. Το `content/v2.json` ορίζει τις 5 ενότητες, ποια θέματα περιέχει η καθεμία και σε ποια ενότητα πάει κάθε ερώτηση και εργαστήριο.

Θέματα, κάρτες, ερωτήσεις και εργαστήρια με `"ver": "v1"` εμφανίζονται μόνο στη v1.1 και με `"ver": "v2"` μόνο στη v2.0. Χωρίς `ver` ισχύουν και για τις δύο. Ένα βήμα εργαστηρίου μπορεί να έχει `"output"` (προσομοιωμένη έξοδος) και ένα εργαστήριο `"trouble": true` (troubleshooting).

Μετά από κάθε αλλαγή στο `content/`, τρέξε:

```
python3 scripts/build_content.py
```

Το script ενώνει τα αρχεία στο `app/src/main/assets/` και ελέγχει τις απαντήσεις, τα IDs και τη συνέπεια των IOS prompts στα εργαστήρια.

> Δεν είναι επίσημο υλικό της Cisco. Χρησιμοποίησέ το μαζί με τον επίσημο οδηγό και το Packet Tracer.

## Build
- Android Studio: άνοιξε τον φάκελο και τρέξε το `app`.
- Γραμμή εντολών: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- GitHub Actions: κάθε push παράγει το APK ως artifact `ccna-trainer-apk`.
