# rec-model/tests/test_multi_task.py
import pytest
import torch
from rec_model.rank.multi_task import MultiTaskRankModel


class TestMultiTaskRankModel:
    def test_forward_returns_all_objectives(self):
        model = MultiTaskRankModel(
            num_users=1000,
            num_items=10000,
            embedding_dim=64,
            hidden_dim=128
        )
        user_ids = torch.tensor([1, 2, 3])
        item_ids = torch.tensor([10, 20, 30])
        
        outputs = model(user_ids, item_ids)
        
        assert "ctr" in outputs
        assert "like" in outputs
        assert "collect" in outputs
        assert "follow" in outputs
        assert "finish" in outputs

    def test_predictions_are_probabilities(self):
        model = MultiTaskRankModel(
            num_users=1000,
            num_items=10000,
            embedding_dim=64,
            hidden_dim=128
        )
        user_ids = torch.tensor([1, 2, 3])
        item_ids = torch.tensor([10, 20, 30])
        
        outputs = model(user_ids, item_ids)
        
        for key, pred in outputs.items():
            assert torch.all(pred >= 0) and torch.all(pred <= 1)

    def test_weighted_score(self):
        model = MultiTaskRankModel(
            num_users=1000,
            num_items=10000,
            embedding_dim=64,
            hidden_dim=128
        )
        user_ids = torch.tensor([1, 2])
        item_ids = torch.tensor([10, 20])
        
        score = model.weighted_score(user_ids, item_ids)
        
        assert score.shape == (2,)
        assert torch.all(score >= 0) and torch.all(score <= 1)
