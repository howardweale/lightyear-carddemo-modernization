/* Linux-only display-byte ports. No mainframe calling convention is emulated. */
#include <string.h>

int BRPACK(const char *amount, const char *flags, char *code) {
    const char *rc = "    ";
    if (amount[7] != 'C' && amount[7] != 'F') rc = "PACK";
    for (int i = 0; i < 7; i++) {
        if (amount[i] < '0' || amount[i] > '9') rc = "PACK";
    }
    if (rc[0] == ' ') {
        if (!memcmp(amount, "0000000", 7)) rc = "ZERO";
        else if (flags[1] != '0' || !memchr("048C", flags[0], 4)) rc = "BITS";
    }
    memcpy(code, rc, 4);
    return 0;
}

int BRTARIF(const char *digits, const char *tier, const char *flags, char *out) {
    int amount = 0;
    for (int i = 0; i < 7; i++) amount = amount * 10 + digits[i] - '0';
    int factor = *tier == '1' ? 37 : (*tier == '2' ? 23 : 11);
    int fee = (amount * factor + 5000) / 10000;
    if (fee < 9) fee = 9;
    if (fee > 3500) fee = 3500;
    if (*flags == '4' || *flags == 'C') fee /= 2;
    if (*flags == '8' || *flags == 'C') fee += 75;
    for (int i = 5; i >= 0; i--) {
        out[i] = '0' + fee % 10;
        fee /= 10;
    }
    return 0;
}
