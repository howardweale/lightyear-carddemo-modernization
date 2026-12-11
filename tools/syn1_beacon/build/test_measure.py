"""Public objdump transcripts for the hosted native build check."""
import unittest

from . import measure


def sections(fmt, *names):
    rows = [f"  {index} {name}  00000100  00000000  00000000  00000100  2**2"
            for index, name in enumerate(names)]
    return "\n".join([f"quicknet: file format {fmt}", "Sections:",
                      "Idx Name  Size  VMA  LMA  File off  Algn", *rows])


ELF = "elf64-x86-64"
PE = "pei-x86-64"
EMPTY = "Entry 6 0000000000000000 00000000 Debug Directory\n"
NONEMPTY = "Entry 6 0000000000251000 0000001c Debug Directory\n"
TABLE = "Type                Size     Rva      Offset\n"


class MeasurementTests(unittest.TestCase):
    def test_linux_clean(self):
        measure.check_debug_info("linux", sections(ELF, ".text", ".rodata"), "")

    def test_linux_debug_sections(self):
        for name in (".debug", ".debug_info", ".debug_line.dwo"):
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "^debug-info-present$"):
                measure.check_debug_info("linux", sections(ELF, ".text", name), "")

    def test_windows_empty_or_non_codeview(self):
        for headers in (EMPTY, EMPTY + "DLL Name: codeview.dll\n", NONEMPTY + TABLE + " 16           Repro 00000000 00000000 00000000\n"):
            measure.check_debug_info("win32", sections(PE, ".text"), headers)

    def test_windows_buildid(self):
        with self.assertRaisesRegex(ValueError, "^debug-info-present$"):
            measure.check_debug_info("win32", sections(PE, ".text", ".buildid"), EMPTY)

    def test_windows_codeview_without_buildid(self):
        for label in ("CodeView", "unknown"):
            with self.subTest(label=label), self.assertRaisesRegex(ValueError, "^debug-info-present$"):
                measure.check_debug_info("win32", sections(PE, ".text", ".rdata"),
                                         NONEMPTY + TABLE + f"  2 {label} 00000022 0025101c 0024f61c\n")

    def test_missing_or_inconsistent_inspection(self):
        for platform, listing, headers in (
            ("linux", "", ""), ("linux", sections(PE, ".text"), ""),
            ("win32", sections(PE), EMPTY), ("win32", sections(PE, ".text"), ""),
            ("win32", sections(PE, ".text"), NONEMPTY), ("win32", sections(PE, ".text"), NONEMPTY + TABLE),
            ("win32", sections(PE, ".text"), EMPTY.replace("00000000 Debug", "0000001c Debug")),
        ):
            with self.subTest(platform=platform, headers=headers), self.assertRaisesRegex(ValueError, "^debug-info-present$"):
                measure.check_debug_info(platform, listing, headers)

    def test_differing_or_missing_members(self):
        self.assertEqual(measure.differences({"both": [3, "a"], "only-a": []},
                                             {"both": [3, "b"], "only-b": []}),
                         ["both", "only-a", "only-b"])
