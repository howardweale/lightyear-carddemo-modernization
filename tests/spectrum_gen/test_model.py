"""Small language fixtures, independent of acquisition/evaluation material."""
import io
from pathlib import Path
import tarfile
import tempfile
import unittest

from lightyear_spectrum.gen.model import (ModelError, build_model, canonical, expand,
                                          dependency_closure, lex, picture_size, source_files)
from lightyear_spectrum.gen.targets import build_targets


def program(data, procedure="MAIN.\n GOBACK.", environment=""):
    return ("identification division.\nprogram-id. P.\n" + environment +
            "\ndata division.\nworking-storage section.\n" + data +
            "\nprocedure division.\n" + procedure).encode()


class ModelTests(unittest.TestCase):
    def test_free_format_deep_paragraph_and_operand_continuation(self):
        raw = program("01 A PIC 9.", "            MAIN.\n MOVE 0 TO\n            A.\n GOBACK.\n            LAST.\n GOBACK.")
        self.assertEqual([q["name"] for q in build_model({"p.cbl": raw})["programs"][0]["paragraphs"]], ["MAIN", "LAST"])

    def test_implicit_entry_before_first_named_paragraph(self):
        raw = program("01 A PIC 9.", " DISPLAY A\n GOBACK.\nLAST.\n GOBACK.")
        self.assertEqual(build_model({"p.cbl": raw})["programs"][0]["paragraphs"][0]["name"], "<entry>")
    def test_static_call_closure_includes_transitive_dependencies(self):
        first = program("01 X PIC 9.", "MAIN.\n CALL 'Q'\n GOBACK.")
        second = program("01 X PIC 9.", "MAIN.\n CALL 'P'\n GOBACK.").replace(b"program-id. P.", b"program-id. Q.")
        model = build_model({"p.cbl": first, "q.cbl": second})
        self.assertEqual(dependency_closure(model, ["P"]), ["P", "Q"])
    def test_pictures(self):
        for picture, usage, separate, size in (
                ("S9(11)", "COMP-3", False, 6), ("9(8)", "COMP-3", False, 5),
                ("9(4)", "COMP-5", False, 2), ("9(9)", "BINARY", False, 4),
                ("S9(13)", "DISPLAY", True, 14), ("-(11)9", "DISPLAY", False, 12),
                ("S9(7)V99", "DISPLAY", False, 9), ("N(3)", "NATIONAL", False, 6)):
            with self.subTest(picture=picture):
                self.assertEqual(picture_size(picture, usage, separate)["bytes"], size)

    def test_nested_copy_replacing_offsets_and_conditions(self):
        files = {"p.cbl": program("COPY OUTER REPLACING ==:P:== BY ==A==."),
                 "outer.cpy": b"01 :P:-REC.\n COPY INNER.\n 05 :P:-TAIL PIC X.\n",
                 "inner.cpy": b"05 :P:-N PIC S9(5) COMP-3.\n 88 :P:-READY VALUE 1.\n05 :P:-TEXT PIC X(4).\n"}
        model = build_model(files)
        fields = {f["name"]: f for f in model["programs"][0]["fields"]}
        self.assertEqual(fields["A-REC"]["size_max"], 8)
        self.assertEqual(fields["A-TAIL"]["offset_max"], 7)
        self.assertEqual(fields["A-N"]["conditions"][0]["name"], "A-READY")
        self.assertEqual(fields["A-N"]["source"]["file"], "inner.cpy")

    def test_redefines_and_odo(self):
        model = build_model({"p.cbl": program("""01 REC.
 05 N PIC 9.
 05 ITEMS OCCURS 0 TO 3 DEPENDING ON N.
  10 A PIC X(2).
  10 B REDEFINES A PIC 9(2).
 05 TAIL PIC X.
01 OTHER REDEFINES REC PIC X(8).""")})
        fields = {f["name"]: f for f in model["programs"][0]["fields"]}
        self.assertEqual((fields["REC"]["size_min"], fields["REC"]["size_max"]), (2, 8))
        self.assertEqual((fields["TAIL"]["offset_min"], fields["TAIL"]["offset_max"]), (1, 7))
        self.assertEqual(fields["A"]["offset_max"], fields["B"]["offset_max"])

    def test_fixed_format_comment_sequence_and_literal_continuation(self):
        raw = b'000100 01 A PIC X(4) VALUE "AB\n000200-    "CD". ignored at column 73                                    seq\n000300* ignore this\n'
        tokens = lex(raw, "x.cpy", "fixed")
        self.assertIn('"ABCD"', [t.text for t in tokens])
        self.assertNotIn("IGNORE", [t.text for t in tokens])
        self.assertEqual(next(t.line for t in tokens if t.text == '"ABCD"'), 1)

    def test_inline_comments_do_not_consume_literals(self):
        tokens = lex(b'01 A PIC X(3) VALUE "*>x". *> real comment', "x.cpy", "free")
        self.assertEqual(tokens[-2].text, '"*>x"')

    def test_prefixed_literals_and_multitoken_replacing(self):
        self.assertEqual(lex(b'01 R PIC X VALUE x"aF".', "x", "free")[-2].text, 'x"aF"')
        files = {"p.cbl": program("COPY A REPLACING ==PIC X== BY ==PIC 9==."),
                 "a.cpy": b"01 R PIC X(2)."}
        self.assertEqual(build_model(files)["programs"][0]["fields"][0]["picture"], "9(2)")

    def test_float_and_group_usage_inheritance(self):
        model = build_model({"p.cbl": program("01 F COMP-1.\n01 R USAGE COMP-3.\n05 N PIC S9(5).")})
        fields = model["programs"][0]["fields"]
        self.assertEqual([fields[i]["size_max"] for i in (0, 1)], [4, 3])

    def test_return_code_read_is_not_assignment(self):
        model = build_model({"p.cbl": program("01 X PIC 9.", "MAIN.\n IF RETURN-CODE = 0 DISPLAY X END-IF.\n GOBACK.")})
        self.assertEqual(model["programs"][0]["paragraphs"][0]["return_codes"], [])

    def test_copy_cycle_and_ambiguous_copy_fail(self):
        with self.assertRaisesRegex(ModelError, "copy-cycle"):
            expand({"a.cpy": b"COPY A."}, "a.cpy")
        with self.assertRaisesRegex(ModelError, "copy-not-unique"):
            expand({"p.cbl": b"COPY A.", "x/a.cpy": b"", "y/a.cpy": b""}, "p.cbl")

    def test_unsupported_storage_never_silently_sizes(self):
        with self.assertRaisesRegex(ModelError, "unsupported-storage"):
            build_model({"p.cbl": program("01 R.\n05 A PIC 9(4) COMP SYNC.")})

    def test_procedure_and_target_locations(self):
        model = build_model({"p.cbl": program("01 RC PIC 99.\n01 X PIC 99.", """MAIN.
 MOVE 16 TO RETURN-CODE
 CALL X
 EXEC SQL UPDATE ACCOUNT SET N = 1 END-EXEC.
LAST.
 GOBACK.""")})
        p = model["programs"][0]
        self.assertEqual([q["name"] for q in p["paragraphs"]], ["MAIN", "LAST"])
        self.assertEqual(len(p["paragraphs"][0]["sql"]), 1)
        targets = build_targets(model)["targets"]
        self.assertEqual({t["kind"] for t in targets}, {"observable-paragraph", "dynamic-call"})
        self.assertTrue(all(t["source"]["start"] > 0 for t in targets))

    def test_determinism_under_input_order(self):
        files = {"p.cbl": program("COPY A."), "a.cpy": b"01 R PIC X."}
        first = build_model(files)
        second = build_model(dict(reversed(list(files.items()))))
        self.assertEqual(canonical(first), canonical(second))
        self.assertEqual(canonical(build_targets(first)), canonical(build_targets(second)))

    def test_archive_traversal_link_and_duplicate_refused(self):
        for names, link in ((("../p.cbl",), False), (("p.cbl",), True), (("p.cbl", "p.cbl"), False)):
            with tempfile.TemporaryDirectory() as directory:
                path = Path(directory) / "source.tar"
                with tarfile.open(path, "w") as archive:
                    for name in names:
                        info = tarfile.TarInfo(name)
                        if link:
                            info.type, info.linkname = tarfile.SYMTYPE, "outside"
                        else:
                            info.size = 1
                        archive.addfile(info, None if link else io.BytesIO(b"x"))
                with self.assertRaises(ModelError):
                    source_files(path)


if __name__ == "__main__":
    unittest.main()
