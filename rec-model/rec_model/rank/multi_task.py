# rec-model/rec_model/rank/multi_task.py
import torch
import torch.nn as nn
from typing import Dict


class MultiTaskRankModel(nn.Module):
    """多目标精排模型：预测点击、点赞、收藏、关注、完播"""
    
    OBJECTIVES = ["ctr", "like", "collect", "follow", "finish"]
    DEFAULT_WEIGHTS = {"ctr": 0.3, "like": 0.25, "collect": 0.2, "follow": 0.15, "finish": 0.1}
    
    def __init__(self, num_users: int, num_items: int, 
                 embedding_dim: int = 64, hidden_dim: int = 128):
        super().__init__()
        
        self.user_embedding = nn.Embedding(num_users, embedding_dim)
        self.item_embedding = nn.Embedding(num_items, embedding_dim)
        
        # 共享底层
        self.shared_layer = nn.Sequential(
            nn.Linear(embedding_dim * 2, hidden_dim),
            nn.ReLU(),
            nn.Dropout(0.1),
            nn.Linear(hidden_dim, hidden_dim),
            nn.ReLU()
        )
        
        # 各目标独立塔
        self.towers = nn.ModuleDict({
            obj: nn.Sequential(
                nn.Linear(hidden_dim, hidden_dim // 2),
                nn.ReLU(),
                nn.Linear(hidden_dim // 2, 1),
                nn.Sigmoid()
            ) for obj in self.OBJECTIVES
        })
    
    def forward(self, user_ids: torch.Tensor, item_ids: torch.Tensor) -> Dict[str, torch.Tensor]:
        user_emb = self.user_embedding(user_ids)
        item_emb = self.item_embedding(item_ids)
        
        combined = torch.cat([user_emb, item_emb], dim=1)
        shared = self.shared_layer(combined)
        
        outputs = {}
        for obj in self.OBJECTIVES:
            outputs[obj] = self.towers[obj](shared).squeeze(-1)
        
        return outputs
    
    def weighted_score(self, user_ids: torch.Tensor, item_ids: torch.Tensor,
                       weights: Dict[str, float] = None) -> torch.Tensor:
        if weights is None:
            weights = self.DEFAULT_WEIGHTS
        
        outputs = self.forward(user_ids, item_ids)
        score = torch.zeros(user_ids.size(0), device=user_ids.device)
        
        for obj, weight in weights.items():
            score += weight * outputs[obj]
        
        return score
