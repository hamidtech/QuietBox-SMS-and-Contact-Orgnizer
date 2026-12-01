# Iranian mobile prefix registry

QuietBox can show a compact carrier badge for a verified allocation in an Iranian mobile conversation. The registry runs on the device. It covers every mobile-service range in the current CRA numbering plan, including ranges for which a carrier badge is unavailable. The plan is authoritative for mobile classification, while the carrier name can require additional allocation evidence. [ITU national numbering plans](https://www.itu.int/oth/T0202000066/en) · [CRA plan dated August 24, 2026](https://www.itu.int/dms_pub/itu-t/oth/02/02/T02020000660035PDFE.pdf)

Mobile number portability lets a subscriber switch networks while keeping the same digits. A badge describes the published number-block attribution. An MVNO subscriber may also use more than one host network. The badge never determines message routing, sender trust, spam status or eligibility for replies. Two recipients on the same operator retain distinct destination numbers and drafts. [Iranian portability resolution, session 189](https://naderjafari.com/resolutions/cra/1393/189-1)

## Named allocations

National prefixes below include the trunk zero. Subranges match before broader ranges.

| Badge | Number blocks | Attribution evidence |
| --- | --- | --- |
| `IR-MCI` | `091`, `0990`–`0994`, `0996` | [ITU historical allocation table](https://www.ituob.org/issues/1000-en/) · [Digiato](https://digiato.com/iran-technology-news/prefix-of-hamrah-aval-numbers) · [0996 reporting](https://gooyatech.com/pish-shomare-0996-mci/) |
| `IR-Irancell` | `0900`–`0905`, `0930`, `0933`, `0935`–`0939` | [ITU historical allocation table](https://www.ituob.org/issues/1000-en/) · [Digiato](https://digiato.com/iran-technology-news/prefix-of-irancell-numbers) |
| `IR-Rightel` | `0920`–`0923` | [Digiato](https://digiato.com/iran-technology-news/rightel-sim-numbers-prefix) |
| `IR-Taliya` | `0932` | [ITU historical allocation table](https://www.ituob.org/issues/1000-en/) · [Operator SIM page](https://taliya.ir/fa/simcard/) |
| `IR-Spadan`, `IR-TeleKish` | `09313`, `09347` respectively | [ITU historical allocation table](https://www.ituob.org/issues/1000-en/) |
| `IR-Shatel` | `099810`–`099827` | [Shatel's launch announcement, reported by Eghtesad Rasa](https://eghtesadrasa.ir/it/15471-%D8%B1%D9%86%D8%AC-%D8%AC%D8%AF%DB%8C%D8%AF-%D8%B4%D9%85%D8%A7%D8%B1%D9%87-%D8%B3%DB%8C%D9%85%E2%80%8C%DA%A9%D8%A7%D8%B1%D8%AA%E2%80%8C%D9%87%D8%A7%DB%8C-%D8%B4%D8%A7%D8%AA%D9%84%E2%80%8C%D9%85%D9%88%D8%A8%D8%A7%DB%8C%D9%84-%D8%A8%D8%A7-%DA%A9%D8%AF%D9%87%D8%A7%DB%8C-%DB%B2%DB%B6-%D9%88-%DB%B2%DB%B7-%D8%A8%D9%87-%D8%A8%D8%A7%D8%B2%D8%A7%D8%B1-%D8%A7%D8%B1%D8%AA%D8%A8%D8%A7%D8%B7%D8%A7%D8%AA-%DA%A9%D8%B4%D9%88%D8%B1-%D8%B9%D8%B1%D8%B6%D9%87-%D8%B4%D8%AF) |
| `IR-LotusTel` | `099900`–`099903` | [CRA numbering blocks](https://www.itu.int/dms_pub/itu-t/oth/02/02/T02020000660035PDFE.pdf) · [Published LotusTel attribution](https://alihoseiny.github.io/ngx-persian/miscellaneous/variables.html) |
| `IR-Aptel` | `099910`, `099911`, `099913` | [Aptel](https://www.aptel.ir/) · [GooyaTech](https://gooyatech.com/pish-shomare-mci-irancell-rightel/) |
| `IR-AzarTel` | `099914` | [Launch announcement quoting Negin Ertebat Ava](https://itanalyze.com/%D8%B9%D8%B1%D8%B6%D9%87-%D8%B3%DB%8C%D9%85-%DA%A9%D8%A7%D8%B1%D8%AA-%D8%A2%D8%B0%D8%B1%D8%AA%D9%84-%D8%A8%D8%A7-%D8%B4%D8%B9%D8%A7%D8%B1-%E2%80%9C%D8%B3%DB%8C%D8%B2%DB%8C%D9%86%D9%84%D9%87-%D8%B3%DB%8C%D8%B2%DB%8C%D9%86-%D8%AF%DB%8C%D9%84%D8%AF%D9%87/) |
| `IR-Fanap` | `099921` | [Fanap Mobile](https://fanapmobile.ir/) · [CRA numbering blocks](https://www.itu.int/dms_pub/itu-t/oth/02/02/T02020000660035PDFE.pdf) |
| `IR-ArianTel` | `099988` | [Operator communications](https://www.linkedin.com/company/ariantel) · [GooyaTech](https://gooyatech.com/pish-shomare-mci-irancell-rightel/) |
| `IR-SamanTel` | `09999` | [SamanTel prefix reporting](https://mobilebnk.com/blog/samantel-mobile-prefix/) |

Some prefixes have incomplete or conflicting public attribution. For example, the plan identifies `099888` and the `099830`–`099832` blocks as mobile services, so QuietBox can classify the number as Iranian mobile and leave its operator unspecified. The `0941` family is outside the mobile-service blocks listed in the plan. Public-trunk `09950` is also outside the mobile classification.

## Normalization and maintenance

- The registry accepts national numbers and international forms using `+98` or `0098`. It also recognizes the bare `98` form already supported by QuietBox for comparisons. Persian and Arabic-Indic digits normalize to ASCII. Unrelated text, extensions, and malformed lengths are rejected.
- Keep the country plan's mobile ranges and named assignments separate in [the registry](../../app/src/main/java/com/example/domain/IranianMobileOperators.kt). Before adding a badge, verify both layers with the latest CRA plan and a regulator, operator announcement, or corroborated industry reporting that identifies the exact allocation.
- [Regression tests](../../app/src/test/java/com/example/IranianMobileOperatorsTest.kt) cover country-code variants, Persian and Arabic-Indic digits, operator and MVNO assignments, and valid mobile ranges without verified carrier attribution.

---

<sub>Made with ❤️ Hamid</sub>
