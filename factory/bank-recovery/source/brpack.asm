BRPACK   CSECT
BRPACK   AMODE 31
BRPACK   RMODE ANY
         STM   14,12,12(13)
         BASR  12,0
         USING *,12
* Three by-reference parameters. Uppercase hex rendering of four
* packed bytes, hex flags, and four display bytes of status.
         LM    2,4,0(1)
         LA    5,7
         LR    6,2
DIGIT    CLI   0(6),C'0'
         BL    BADPACK
         CLI   0(6),C'9'
         BH    BADPACK
         LA    6,1(6)
         BCT   5,DIGIT
         CLI   7(2),C'C'
         BE    SIGNOK
         CLI   7(2),C'F'
         BNE   BADPACK
SIGNOK   CLC   0(7,2),=CL7'0000000'
         BE    NILAMT
         CLI   1(3),C'0'
         BNE   BADFLAG
         CLI   0(3),C'0'
         BE    ACCEPT
         CLI   0(3),C'4'
         BE    ACCEPT
         CLI   0(3),C'8'
         BE    ACCEPT
         CLI   0(3),C'C'
         BNE   BADFLAG
ACCEPT   MVC   0(4,4),=CL4'    '
         B     LEAVE
BADPACK  MVC   0(4,4),=CL4'PACK'
         B     LEAVE
NILAMT   MVC   0(4,4),=CL4'ZERO'
         B     LEAVE
BADFLAG  MVC   0(4,4),=CL4'BITS'
LEAVE    LM    14,12,12(13)
         XR    15,15
         BR    14
         LTORG
         END   BRPACK
