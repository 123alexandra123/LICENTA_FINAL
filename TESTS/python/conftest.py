"""configureaza marcajele si optiunile comune folosite de suitele pytest"""

import pytest
import sys
import os


PROJECT_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
if PROJECT_ROOT not in sys.path:
    sys.path.insert(0, PROJECT_ROOT)


def pytest_configure(config):
    """
    inregistreaza marcajele pytest folosite pentru separarea tipurilor de teste

    @param config configuratia pytest in care sunt adaugate marcajele proiectului
    """
    config.addinivalue_line(
        "markers", "integration: teste de integrare care necesita serviciile pornite"
    )
    config.addinivalue_line(
        "markers", "unit: teste unitare care ruleaza fara dependente externe"
    )
    config.addinivalue_line(
        "markers", "slow: teste care pot dura mai mult"
    )
