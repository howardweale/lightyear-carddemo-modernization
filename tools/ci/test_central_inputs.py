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
            with self.assertRaises(ValueError):
                c.jar("probe",f,hit=True,opener=acquire)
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
                with self.assertRaises(HTTPError):
                    c.jar("otel",f,hit=False,opener=get,sleep=Mock())
                self.assertFalse(f.exists())
                self.assertEqual(get.call_count,count)
        self.assertEqual(c.delay("Thu, 01 Jan 1970 00:01:15 GMT",0),75)

    def test_bad_fetched_digest_refuses_once(self):
        with TemporaryDirectory() as d:
            f=Path(d)/"artifact.jar"
            get=Mock(return_value=io.BytesIO(b"invalid"))
            with self.assertRaises(ValueError):
                c.jar("otel",f,hit=False,opener=get)
            self.assertFalse(f.exists())
            get.assert_called_once()


class MavenSeedKeyTests(unittest.TestCase):
    # Maven banners from trusted-main job 146294157243 and PR job 148540028270.
    # The JDK release fixture uses the vendor and resolved Temurin build from those logs.
    AZURE = (
        "Apache Maven 3.9.11 (3e54c93a704957b63ee3494413a2b544fd3d825b)\n"
        "Maven home: /home/runner/work/_temp/apache-maven-3.9.11\n"
        "Java version: 21.0.13.1, vendor: Eclipse Adoptium, runtime: /usr/lib/jvm/temurin-21-jdk-amd64\n"
        "Default locale: en, platform encoding: UTF-8\n"
        'OS name: "linux", version: "7.0.0-1020-azure", arch: "amd64", family: "unix"\n'
    )
    AWS = AZURE.replace("7.0.0-1020-azure", "7.0.0-1018-aws")
    RELEASE = 'IMPLEMENTOR="Eclipse Adoptium"\nJAVA_RUNTIME_VERSION="21.0.13+2"\n'
    PIN = ("bcfe4fe305c962ace56ac7b5fc7a08b87d5abd8b7e89027ab251069faebee516"
           "b0ded8961445d6d91ec1985dfe30f8153268843c89aa392733d1a3ec956c9978")
    ROOT = Path(__file__).resolve().parents[2]

    def key(self, **changes):
        args = dict(
            target="judge", pom=self.ROOT / c.POMS["judge"],
            helpers=[Path(c.__file__).with_name(name) for name in (
                "central_inputs.py", "cloudbank_maven_cache.py", "central_retry_mirror.py",
                "qualify_maven_http_retries.py",
            )],
            distribution_sha512=self.PIN, jdk_release=self.RELEASE, maven_banner=self.AZURE,
            runner_os="Linux", runner_arch="X64",
        )
        args.update(changes)
        return c.maven_seed_key(**args)

    def test_observed_banners_and_relocated_installations(self):
        azure = self.key()
        aws = self.key(maven_banner=self.AWS)
        self.assertEqual(azure, aws)
        moved = self.AWS.replace("/home/runner/work/_temp", "/opt/build").replace("/usr/lib/jvm", "/opt/jdk")
        self.assertEqual(aws, self.key(maven_banner=moved))
        self.assertRegex(azure, r"^central-v2-judge-Linux-X64-[a-f0-9]{64}$")
        print(f"Azure key: {azure}\nAWS key:   {aws}")

    def test_toolchain_and_platform_changes_miss(self):
        for change in (
            {"distribution_sha512": "1" * 128},
            {"jdk_release": self.RELEASE.replace("+2", "+3")},
            {"jdk_release": self.RELEASE.replace("Eclipse Adoptium", "Other Vendor")},
            {"maven_banner": self.AZURE.replace("3e54c", "4e54c")},
            {"runner_os": "Windows"}, {"runner_arch": "ARM64"}, {"target": "format"},
        ):
            with self.subTest(field=next(iter(change))):
                self.assertNotEqual(self.key(), self.key(**change))

    def test_pom_and_helper_contents_change_key(self):
        with TemporaryDirectory() as tmp:
            pom = Path(tmp) / "pom.xml"
            pom.write_bytes((self.ROOT / c.POMS["judge"]).read_bytes() + b"\n")
            self.assertNotEqual(self.key(), self.key(pom=pom))
            helper = Path(tmp) / "central_inputs.py"
            helper.write_bytes(b"# fixture\n")
            before = self.key(helpers=[helper])
            helper.write_bytes(b"# changed fixture\n")
            self.assertNotEqual(before, self.key(helpers=[helper]))

    def test_incomplete_toolchain_identity_refuses(self):
        for change in (
            {"distribution_sha512": ""}, {"maven_banner": "unknown"},
            {"jdk_release": 'JAVA_RUNTIME_VERSION="21.0.13+2"'},
            {"jdk_release": self.RELEASE.replace("+2", "")},
            {"jdk_release": self.RELEASE + 'IMPLEMENTOR="Other Vendor"'},
        ):
            with self.subTest(field=next(iter(change))), self.assertRaises(ValueError):
                self.key(**change)

    def test_key_command_uses_the_release_file_and_verified_pin(self):
        with TemporaryDirectory() as tmp:
            folder = Path(tmp)
            (folder / "release").write_text(self.RELEASE, encoding="utf-8")
            output = folder / "output"
            env = dict(JAVA_HOME=tmp, RUNNER_TEMP=tmp, RUNNER_OS="Linux", RUNNER_ARCH="X64",
                       CENTRAL_MAVEN_DISTRIBUTION_SHA512=self.PIN, GITHUB_OUTPUT=str(output))
            with patch.dict(c.os.environ, env), patch("sys.argv", ["central_inputs.py", "key", "judge"]), \
                    patch.object(c.subprocess, "check_output", return_value=self.AWS) as banner:
                c.main()
            banner.assert_called_once_with(["mvn", "--version"], text=True)
            self.assertEqual(output.read_text().splitlines(), ["key=" + self.key()])
