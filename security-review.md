# Privacy and Security Review

# **Data Privacy and Permissions**

AchieveR follows Android's data minimisation guidance by requiring internet access for catalogue searches and artwork, without requesting location, contacts, camera or external storage access in the supplied manifest. No gaming account, password or API key is required. Search terms and remote game identifiers are sent to Steam or PSRay; these services and image hosts may also receive IP addresses. Users should be informed of this third-party processing before release.

# **Storage and Transmission Security**

Game titles, platform information and achievement progress are stored as JSON in private SharedPreferences (MODE\_PRIVATE). This restricts ordinary access by other apps but does not provide application-level encryption. The manifest enables Android backup; its backup rules require review. Catalogue requests use HttpsURLConnection with standard TLS validation, timeouts and disabled automatic redirects. Search terms are URL-encoded, remote detail identifiers are checked, and image URLs must begin with HTTPS before being passed to Coil.

# **Compliance and Remediation**

The implementation follows least privilege, internal storage and secure transmission principles (Android Developers, n.d.). However, imported responses are read without explicit size limits, and image hosts are not allowlisted. Production improvements include bounding response sizes, validating remote fields and image destinations, reviewing backup exclusions, and encrypting sensitive information if introduced. Dependencies should be checked for vulnerabilities. A privacy notice and review of provider terms, artwork rights and attribution are needed before publication. Offline manual tracking reduces dependence on external services but does not eliminate their reliability risks.

# **Reference**

Android Developers (n.d.) Design for Safety. Available at: https\://developer.android.com/quality/privacy-and-security (Accessed: 2 December 2026).