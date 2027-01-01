"""Recorded synthetic walkthroughs. Never an approval, live feed or history entry."""
from copy import deepcopy


def walkthrough(user, workload, services):
    if not user.inspect or user.tenant != "demo" or workload.scope not in user.scopes:
        return None
    story = _STORIES.get(workload.estate)
    if (story and (*workload.scope, workload.reader) == tuple(story["key"].split("/"))
            and all(s.tenant == user.tenant and s.scope == workload.scope for s in services)
            and [s.service for s in services] == story["services"]):
        return deepcopy(story)
    return None


_STORIES = {'retail': {'key': 'retail/pricing/mixed-versions/paired',
            'services': ['checkout', 'pricing'],
            'steps': [{'label': 'Stall',
                       'title': 'Checkout kept waiting after the headers arrived',
                       'text': 'During an earlier rehearsal, pricing accepted a request but left the body '
                               'unfinished. Checkout 1.0.0 stalled during the upgrade and again after '
                               'rollback. Even 2.0.1 returned some errors just past the caller’s limit.',
                       'flow': [['Checkout', 'Asks for a quote'],
                                ['Pricing', 'Starts a reply'],
                                ['Caller', 'Still waiting']],
                       'stats': [['2.00 s', 'Caller limit'],
                                 ['4', 'Original checkout stalls'],
                                 ['2', 'Resets in that run']],
                       'note': 'Restoring the old binary could bring the delay back. Test the rollback '
                               'version against the same deadline as the upgrade.'},
                      {'label': 'Deadline',
                       'title': 'Leave time for the last byte',
                       'text': 'Both revised checkouts allowed 1.8 seconds for pricing. The clock for '
                               'checkout ran from before connecting until the caller had a complete '
                               'response. Delayed final bytes made the difference visible.',
                       'flow': [['1.60 s delay', '200 · Quote received'],
                                ['1.95 s delay', '503 · Unavailable'],
                                ['3.30 s delay', '503 · Unavailable']],
                       'stats': [['10 of 10', 'Stalls returned 503'],
                                 ['1,807.48 ms', 'Longest checkout'],
                                 ['193 ms', 'Approx. time left']],
                       'note': 'A prompt error is the expected result for stalled pricing. The caller can '
                               'recover without waiting indefinitely. These are observed times from one '
                               'rehearsal.'},
                      {'label': 'Rollback',
                       'title': 'Change the services one at a time',
                       'text': 'The rehearsal covered all four old and new pairings. Checkout rolled back '
                               'from 2.0.2 to the corrected 1.0.1. Pricing rolled back from 2.0.1 to '
                               '1.0.0. Each clean reset included both rollback steps.',
                       'flow': [['First reset', '914 checks'],
                                ['Second reset', '914 checks'],
                                ['Extra controls', '214 checks']],
                       'stats': [['2,042', 'Checks matched'],
                                 ['1,295', 'Checkout responses'],
                                 ['0', 'Over two seconds']],
                       'note': 'This result applies to the corrected pair. The original checkout’s '
                               'failures remain on record. A technical rehearsal cannot establish delivery '
                               'savings.'},
                      {'label': 'Trial',
                       'title': 'Would the same upgrade take less effort?',
                       'text': 'The proposed trial gives two comparable teams the same independently '
                               'qualified starting pair. A custodian would randomly assign one team to use '
                               'Lightyear. Both must meet the same delivery, timing and rollback tests.',
                       'flow': [['Freeze', 'Common starting point'],
                                ['Compare', 'Separate teams'],
                                ['Verify', 'Blind acceptance']],
                       'stats': [['1', 'Coupled group'],
                                 ['2', 'Proposed teams'],
                                 ['Pending', 'Benefit estimate']],
                       'note': 'Hold assignment until the starting point, teams, prices and limits are '
                               'approved. Count rework and rollback. Consider another group only if both '
                               'deliveries pass within limits and both hours and total cost fall.'}]},
 'logistics-demo': {'key': 'logistics-demo/stock/reserve-last-unit/rule',
                    'services': ['reservations', 'stock'],
                    'steps': [{'label': 'Race',
                               'title': 'A hundred orders compete for the last unit',
                               'text': 'The winning order lost its reply after the reservation committed. '
                                       'When every order tried again, order 5 recovered its existing hold. '
                                       'The other 99 kept their original rejection.',
                               'flow': [['Request', 'One unit left'],
                                        ['Lost reply', 'Hold committed'],
                                        ['Same order', 'Original hold returned']],
                               'stats': [['100', 'Competing orders'],
                                         ['1', 'Reservation'],
                                         ['99', 'Stable rejections']],
                               'note': 'A missing reply does not mean the write failed. Replaying the same '
                                       'order must return its recorded outcome without taking stock '
                                       'again.'},
                              {'label': 'Transfer',
                               'title': 'Only one writer can own stock',
                               'text': 'In both handoffs the controller waited for an existing write to '
                                       'finish. A later legacy request waited behind the controller and '
                                       'was rejected as stale. Changing the first order’s quantity changed '
                                       'who got the unit.',
                               'flow': [['Legacy writer', 'Owns version 2'],
                                        ['Transfer', 'Lock and switch'],
                                        ['New writer', 'Owns version 3']],
                               'stats': [['2', 'Handoff cases'],
                                         ['56', 'Forbidden operations denied'],
                                         ['0', 'Late legacy ledger writes']],
                               'note': 'The database checks both the writer and its ownership version. '
                                       'Changing a routing rule alone would leave old clients able to '
                                       'write.'},
                              {'label': 'Before commit',
                               'title': 'The first switch attempt aborted',
                               'text': 'The test killed the controller client inside a transaction. '
                                       'PostgreSQL aborted the change. A fresh connection saw the legacy '
                                       'owner at version 2 and completed the transfer to version 3 once.',
                               'flow': [['Proposed switch', 'Client stops'],
                                        ['Database', 'Old owner remains'],
                                        ['Recovery', 'Finish the transfer']],
                               'stats': [['2 of 2', 'Transactions aborted'],
                                         ['1 per case', 'Final hold'],
                                         ['0', 'Extra transfers']],
                               'note': 'The original order kept its hold when it requested one unit. When '
                                       'it asked for two, it stayed rejected and the second order got the '
                                       'unit. Both paths survived the interruption.'},
                              {'label': 'After commit',
                               'title': 'The switch committed but the reply was lost',
                               'text': 'The test killed the controller client after the database '
                                       'committed. A fresh connection saw the new owner at version 3. It '
                                       'recognized the switch and left the committed record intact.',
                               'flow': [['Commit', 'New owner recorded'],
                                        ['Client stops', 'No confirmation'],
                                        ['Recovery', 'Keep the new owner']],
                               'stats': [['2 of 2', 'Switches recognized'],
                                         ['1 per case', 'Stock event'],
                                         ['0', 'Duplicate applications']],
                               'note': 'All four cases blocked stale requests. Each event updated the SQL '
                                       'projection once, even after redelivery. PostgreSQL stayed up. '
                                       'Database failure and Kafka recovery remain untested.'}]}}
