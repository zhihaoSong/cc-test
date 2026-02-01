# rec-model/rec_model/recall/two_tower.py
import torch
import torch.nn as nn
import torch.nn.functional as F


class UserTower(nn.Module):
    """用户塔：将用户ID映射为128维向量"""
    
    def __init__(self, num_users: int, embedding_dim: int = 128):
        super().__init__()
        self.embedding = nn.Embedding(num_users, embedding_dim)
        self.fc = nn.Sequential(
            nn.Linear(embedding_dim, embedding_dim),
            nn.ReLU(),
            nn.Linear(embedding_dim, embedding_dim)
        )
    
    def forward(self, user_ids: torch.Tensor) -> torch.Tensor:
        x = self.embedding(user_ids)
        x = self.fc(x)
        return F.normalize(x, p=2, dim=1)


class ItemTower(nn.Module):
    """内容塔：将内容ID映射为128维向量"""
    
    def __init__(self, num_items: int, embedding_dim: int = 128):
        super().__init__()
        self.embedding = nn.Embedding(num_items, embedding_dim)
        self.fc = nn.Sequential(
            nn.Linear(embedding_dim, embedding_dim),
            nn.ReLU(),
            nn.Linear(embedding_dim, embedding_dim)
        )
    
    def forward(self, item_ids: torch.Tensor) -> torch.Tensor:
        x = self.embedding(item_ids)
        x = self.fc(x)
        return F.normalize(x, p=2, dim=1)


class TwoTowerModel(nn.Module):
    """双塔模型：用户塔 + 内容塔，计算向量相似度"""
    
    def __init__(self, num_users: int, num_items: int, embedding_dim: int = 128):
        super().__init__()
        self.user_tower = UserTower(num_users, embedding_dim)
        self.item_tower = ItemTower(num_items, embedding_dim)
    
    def forward(self, user_ids: torch.Tensor, item_ids: torch.Tensor) -> torch.Tensor:
        user_emb = self.user_tower(user_ids)
        item_emb = self.item_tower(item_ids)
        return (user_emb * item_emb).sum(dim=1)
    
    def get_user_embedding(self, user_ids: torch.Tensor) -> torch.Tensor:
        return self.user_tower(user_ids)
    
    def get_item_embedding(self, item_ids: torch.Tensor) -> torch.Tensor:
        return self.item_tower(item_ids)
