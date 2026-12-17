# Round-Trip Refactoring: `QueueService.callNextPatient()`

## Code smell yang ditemukan

Versi awal `callNextPatient()` memilih pasien berikutnya dengan **tiga loop yang hampir sama** (EMERGENCY, ELDERLY, lalu NORMAL), dibungkus `if` bersarang sampai 5 tingkat.

| Smell | Bukti di kode lama |
|---|---|
| **Long Method** | ±45 baris untuk satu keputusan sederhana |
| **Deeply Nested Conditionals** | `if (waiting != null)` → `if (size > 0)` → `for` → `if (priority)` → `if (selected == null)` |
| **Duplicated Code** | 3 blok `for` identik, hanya beda konstanta prioritas |
| **Shotgun surgery risk** | Menambah prioritas baru (mis. `PREGNANT`) berarti menambah satu loop lagi |

Diagram alur: [`before.puml`](before.puml) → [`after.puml`](after.puml)

## Teknik refactoring

1. **Reuse enum priority rank.** Memanfaatkan atribut `rank` yang sudah tersedia pada `PriorityLevel` (EMERGENCY=1, ELDERLY=2, NORMAL=3).
2. **Replace loops with a Comparator.** Menggunakan `stream().min(CALL_ORDER)` dengan Comparator berdasarkan `PriorityLevel.getRank()`. Daftar pasien dari repository sudah diurutkan berdasarkan `createdAt` untuk mempertahankan urutan kedatangan pada prioritas yang sama.
3. **Remove unnecessary guards.** Spring Data tidak pernah mengembalikan `null` untuk `List`, jadi `if (waiting != null)` dan `size() > 0` dihapus. `Optional.orElseThrow` menangani antrian kosong.
4. **Extract Method.** `markAsCalled(entry)` dipakai bersama oleh `callNextPatient()` dan `updateStatus()`.

## Metrik

| Metrik | Sebelum | Sesudah |
|---|---|---|
| Baris kode method | 43 | 10 |
| Cyclomatic complexity (perkiraan alur) | ~15 | ~2 |
| Kedalaman nesting maksimum | 6 | 1 |
| Loop duplikat | 3 | 0 |

## Bukti refactoring aman

Unit test `QueueServiceTest` ditulis **sebelum** refactoring dan **tidak diubah sama sekali**:

- `callNext_prioritizesEmergency`
- `callNext_prioritizesElderlyOverNormal`
- `callNext_fifoWithinSamePriority`
- `callNext_emptyQueue_throws`

Seluruh file unit test dipertahankan tanpa perubahan.
Keberhasilan pengujian sebelum dan sesudah refactoring
diverifikasi melalui GitHub Actions.
