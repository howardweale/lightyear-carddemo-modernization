import io
import hashlib
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import Mock, patch
from urllib.error import HTTPError

import central_inputs as c
from central_retry_mirror import retry_after


class CentralTests(unittest.TestCase):
    def test_transient_warm_and_corrupt(self):
        data=b"public-jar"
        with TemporaryDirectory() as d, patch.dict(c.JARS,{"probe":("probe",hashlib.sha256(data).hexdigest(),len(data))}):
            f=Path(d)/"artifact.jar"
            first=HTTPError(c.CENTRAL,429,"rate limited",{"Retry-After":"65"},None)
            acquire=Mock(side_effect=[first,io.BytesIO(data)])
            timer=Mock()
            c.jar("probe",f,hit=False,opener=acquire,sleep=timer)
            self.assertEqual(acquire.call_count,2)
            timer.assert_called_once_with(65)
            c.jar("probe",f,hit=True,opener=acquire)
            self.assertEqual(acquire.call_count,2)
            f.write_bytes(b"altered")
            with self.assertRaises(ValueError):c.jar("probe",f,hit=True,opener=acquire)
            self.assertEqual(acquire.call_count,2)

    def test_prefetch_retry_header(self):
        for values, expected in [(None, 60), (["0"], 60), (["1"], 60), (["60"], 60),
                                 (["65"], 65), (["120"], 120), (["121"], 121),
                                 (["bad"], 121), (["1", "65"], 121),
                                 (["Thu, 01 Jan 1970 00:01:05 GMT"], 65)]:
            with self.subTest(values=values):
                self.assertEqual(retry_after(values, 0.25), expected)

    def test_terminal_responses(self):
        for status,after,count in [(429,"3",2),(403,"3",1),(429,"121",1),(500,None,1)]:
            with self.subTest(status=status,after=after), TemporaryDirectory() as d:
                f=Path(d)/"artifact.jar"
                get=Mock(side_effect=HTTPError(c.CENTRAL,status,"refused",{"Retry-After":after} if after else {},None))
                with self.assertRaises(HTTPError):c.jar("otel",f,hit=False,opener=get,sleep=Mock())
                self.assertFalse(f.exists())
                self.assertEqual(get.call_count,count)
        self.assertEqual(c.delay("Thu, 01 Jan 1970 00:01:15 GMT",0),75)

    def test_bad_fetched_digest_refuses_once(self):
        with TemporaryDirectory() as d:
            f=Path(d)/"artifact.jar"; get=Mock(return_value=io.BytesIO(b"invalid"))
            with self.assertRaises(ValueError):c.jar("otel",f,hit=False,opener=get)
            self.assertFalse(f.exists())
            get.assert_called_once()
