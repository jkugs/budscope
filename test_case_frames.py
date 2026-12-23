import unittest
from check_case_frames import match,accel_records

class CaseTests(unittest.TestCase):
    def test_both_sides(self):
        left,right=accel_records(bytes.fromhex(
            '120d0314 01 00ff ffff 0000 07ff 04 09 0100 f801 0003 0004 02'))
        self.assertEqual(left,dict(side='left',header=255,candidate_axes=(-1,0,2047),tail=4))
        self.assertEqual(right,dict(side='right',header=256,candidate_axes=(-2047,3,4),tail=2))

    def test_battery(self):
        self.assertFalse(match(bytes.fromhex('02020306626363000000')))

    def test_partial_or_unrelated_data(self):
        for frame in ('120d030a01','120d03010102','120d030a03000000000000000000','120d03020100'):
            with self.assertRaises(ValueError):
                accel_records(bytes.fromhex(frame))

if __name__=='__main__':
    unittest.main()
