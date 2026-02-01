# rec-model/tests/test_two_tower.py
import pytest
import torch
from rec_model.recall.two_tower import UserTower, ItemTower, TwoTowerModel


class TestUserTower:
    def test_forward_returns_correct_shape(self):
        tower = UserTower(num_users=1000, embedding_dim=128)
        user_ids = torch.tensor([1, 2, 3])
        
        embeddings = tower(user_ids)
        
        assert embeddings.shape == (3, 128)

    def test_embeddings_are_normalized(self):
        tower = UserTower(num_users=1000, embedding_dim=128)
        user_ids = torch.tensor([1, 2, 3])
        
        embeddings = tower(user_ids)
        norms = torch.norm(embeddings, dim=1)
        
        assert torch.allclose(norms, torch.ones(3), atol=1e-5)


class TestItemTower:
    def test_forward_returns_correct_shape(self):
        tower = ItemTower(num_items=10000, embedding_dim=128)
        item_ids = torch.tensor([1, 2, 3, 4, 5])
        
        embeddings = tower(item_ids)
        
        assert embeddings.shape == (5, 128)


class TestTwoTowerModel:
    def test_forward_returns_similarity_scores(self):
        model = TwoTowerModel(num_users=1000, num_items=10000, embedding_dim=128)
        user_ids = torch.tensor([1, 2])
        item_ids = torch.tensor([10, 20])
        
        scores = model(user_ids, item_ids)
        
        assert scores.shape == (2,)
        assert torch.all(scores >= -1) and torch.all(scores <= 1)
