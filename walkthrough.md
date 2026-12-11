# Security Summary

**Reviewed Files**: 28
**Issues Resolved**: 4

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Document ID & Date Validation | `app/src/main/java/com/example/data/repository/FitTrackRepository.kt` | 53–72, 297–745 | Several delete/update methods accepted unchecked document IDs or date keys before constructing Firestore document references. | Medium | Fixed | Added `requireValidDocId` (`^[a-zA-Z0-9_-]{1,128}$`) and `requireValidDateKey` (`YYYY-MM-DD`) checks before issuing Firestore operations. |
| Profile Photo URI Scheme Allowlist | `app/src/main/java/com/example/data/repository/FitTrackRepository.kt` | 74–78, 178, 228 | User profile `photoUrl` updates accepted arbitrary URI strings without checking the URI scheme. | Medium | Fixed | Added `sanitizePhotoUrl` restricting persisted URIs to `https://` and `content://` schemes and stripping unsafe schemes. |
| Account Deletion Batch Limit | `app/src/main/java/com/example/data/repository/FitTrackRepository.kt` | 770–790 | `deleteAllUserData` deleted all documents in a subcollection in one batch, which would fail for accounts exceeding 500 records. | Medium | Fixed | Chunked batch deletes into groups of 400 documents so full cloud data deletion succeeds at any scale. |
| Sensor Write Throttling | `app/src/main/java/com/example/ui/viewmodel/FitTrackViewModel.kt` | 405–430 | Hardware step counter callbacks could trigger redundant Firestore writes on rapid sensor updates. | Low | Fixed | Added a 10-step / 15-second throttle before syncing step increments to Cloud Firestore. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Authentication & Session Isolation | `app/src/main/java/com/example/ui/auth/GoogleAuthHelper.kt`, `app/src/main/java/com/example/MainActivity.kt` | Uses Google Sign-In via Jetpack Credential Manager exclusively (no anonymous or password fallbacks) and keys ViewModels per signed-in UID. |
| Cloud Firestore Rules & Ownership | `firestore.rules`, `firestore.test.js` | Enforces default-deny catch-all, `request.auth.uid == userId` ownership, strict field allowlists, immutable `userId`/`createdAt`, numeric bounds, and `request.time` timestamp validation (4/4 emulator tests passing). |
| Gemini AI & App Check Attestation | `app/src/main/java/com/example/core/AppCheckInit.kt`, `app/src/main/java/com/example/data/repository/AiCoachRepository.kt` | Initializes Firebase App Check first in `MainActivity.onCreate()` and routes all AI coaching requests through Firebase AI Logic with zero hardcoded or client-embedded API keys. |
| Permissions & Storage Minimization | `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/ui/screens/ProfileScreen.kt` | Requests only `INTERNET`, `ACTIVITY_RECOGNITION`, and `POST_NOTIFICATIONS`, and uses the zero-permission Android Photo Picker (`PickVisualMedia`) for avatar selection. |

## PoC Verification

### Unchecked Document ID & Unsafe Profile Photo URI Guard
#### Summary
| Field | Value |
|---|---|
| Issue Type | Input Validation & URI Scheme Restriction |
| Impact | Medium |
| Affected File | `app/src/main/java/com/example/data/repository/FitTrackRepository.kt:53-78,228` |
| Test Scenario | Calling `deleteNotification(uid, "../../otherUser/doc")` or `updateUserProfile(uid, mapOf("photoUrl" to "javascript:alert(1)"))` |

#### How It Was Fixed
`FitTrackRepository` now validates document identifiers against `^[a-zA-Z0-9_-]{1,128}$`, validates date keys against `YYYY-MM-DD`, and passes `photoUrl` through `sanitizePhotoUrl` which rejects any scheme other than `https://` or `content://`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Caller invokes `deleteNotification` with `"../../otherUser/doc"` or `updateUserProfile` with `"javascript:alert(1)"` | Input enters `FitTrackRepository` |
| 2 | `requireValidDocId` checks `DOC_ID_REGEX` at `FitTrackRepository.kt:62`; `sanitizePhotoUrl` checks scheme prefix at `FitTrackRepository.kt:75` | IllegalArgumentException thrown for traversal ID; unsafe URI stripped |
| 3 | Firestore document reference is never created for the invalid path, and Firestore rules additionally enforce `isValidId` and `isOwner(userId)` | **Handled Safely** |

#### Conclusion
**Fix Verified** - Path traversal identifiers and non-`https`/`content` avatar URIs are blocked at the repository boundary before reaching Firestore or image loading.
